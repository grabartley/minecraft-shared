package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.data.FailureKind;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.WaterRule;
import com.grahambartley.shared.guns.item.GunMods;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.reload.Feeds;
import com.grahambartley.shared.guns.reload.Reloading;
import com.grahambartley.shared.guns.rule.Muzzle;
import com.grahambartley.shared.guns.rule.RecoilKick;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.rule.Shove;
import com.grahambartley.shared.guns.rule.Wear;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public final class Shooting {

  static final int MISFIRE_PUFFS = 2;
  static final double EYE_DROP = 0.1;
  static final double PUFF_SPREAD = 0.05;
  static final double PUFF_SPEED = 0.01;

  private Shooting() {}

  public static GunShooting.Outcome fire(
      final ServerWorld world,
      final LivingEntity shooter,
      final Hand hand,
      final ItemStack gun,
      final float aimSpread,
      @Nullable final LivingEntity target) {
    final Optional<ResolvedGun> resolved = ResolvedGun.of(shooter, hand, gun);
    if (resolved.isEmpty()) {
      return GunShooting.Outcome.NOT_READY;
    }
    final GunSpec spec = resolved.get().spec();
    final GunStats stats = resolved.get().stats();
    final GunState state = GunComponents.state(gun);
    if (resolved.get().blocked()) {
      GunActions.dryClick(shooter, hand, spec);
      return GunShooting.Outcome.BLOCKED;
    }
    if (state.jammed()) {
      GunActions.dryClick(shooter, hand, spec);
      return GunShooting.Outcome.JAMMED;
    }
    if (!ReloadPlan.fireable(spec, state) || !GunReadiness.ready(shooter, hand, stats)) {
      return GunShooting.Outcome.NOT_READY;
    }
    Reloading.stopReloading(shooter);
    final Vec3d muzzle = muzzle(shooter, hand);
    if (state.soaked() && spec.water() == WaterRule.JAM) {
      return jam(shooter, hand, gun, spec, state.withSoaked(false));
    }
    if (shooter.getRandom().nextDouble() < Wear.of(stats).failureChance(state.wear() + 1)) {
      if (spec.failure() == FailureKind.JAM) {
        return jam(shooter, hand, gun, spec, state);
      }
      GunComponents.set(gun, state.sparked());
      world.spawnParticles(
          ParticleTypes.SMOKE,
          muzzle.x,
          muzzle.y,
          muzzle.z,
          MISFIRE_PUFFS,
          PUFF_SPREAD,
          PUFF_SPREAD,
          PUFF_SPREAD,
          PUFF_SPEED);
      GunNoise.play(shooter, spec.sounds().misfire());
      GunActions.play(shooter, hand, spec, GunClip.DRY_CLICK);
      GunEvents.CUE.invoker().cued(shooter, hand, GunEvents.MISFIRE);
      return GunShooting.Outcome.MISFIRE;
    }
    final Vec3d aim = aim(shooter, target);
    final ProjectileEntity shot =
        discharge(
            world, shooter, hand, muzzle, gun, state.chamber(), resolved.get(), aim, aimSpread);
    Blooms.shot(shooter, stats, Aims.share(shooter));
    final GunState fired =
        Feeds.chamberNext(
            spec,
            Casings.spent(
                spec, state.withChamber(ItemStack.EMPTY).withWear(state.wear() + 1).sparked()));
    GunComponents.set(gun, fired);
    if (spec.cycles() && fired.chambered()) {
      GunNoise.play(shooter, spec.sounds().cycle());
    }
    GunMods.wear(gun, GunDefinitions.of(world));
    gun.damage(1, shooter, LivingEntity.getSlotForHand(hand));
    report(world, shooter, hand, muzzle, spec, stats);
    Casings.shot(shooter, hand, spec, stats);
    kick(shooter, aim, stats);
    GunActions.shot(shooter, hand, spec);
    GunEvents.CUE.invoker().cued(shooter, hand, GunEvents.SHOT);
    GunEvents.FIRED
        .invoker()
        .fired(
            new GunEvents.Shot(
                shooter,
                hand,
                gun,
                state.chamber(),
                shot,
                stats.get(GunStat.HEARD_AT),
                resolved.get().effects().tracer().isPresent(),
                stats));
    return GunShooting.Outcome.FIRED;
  }

  public static Vec3d muzzle(final LivingEntity shooter, final Hand hand) {
    return shooter
        .getEyePos()
        .add(
            Muzzle.offset(
                shooter.getRotationVector(),
                shooter.getYaw(),
                Muzzle.rightArm(shooter.getMainArm(), hand),
                shooter.isInSwimmingPose()));
  }

  private static GunShooting.Outcome jam(
      final LivingEntity shooter,
      final Hand hand,
      final ItemStack gun,
      final GunSpec spec,
      final GunState state) {
    GunComponents.set(gun, state.withJammed(true).sparked());
    GunNoise.play(shooter, spec.sounds().click());
    GunNoise.play(shooter, spec.sounds().jam());
    GunActions.play(shooter, hand, spec, GunClip.JAM);
    GunEvents.CUE.invoker().cued(shooter, hand, GunEvents.JAM);
    return GunShooting.Outcome.JAMMED;
  }

  private static Vec3d aim(final LivingEntity shooter, @Nullable final LivingEntity target) {
    return target == null
        ? shooter.getRotationVector()
        : target.getBoundingBox().getCenter().subtract(shooter.getEyePos());
  }

  @Nullable
  private static ProjectileEntity discharge(
      final ServerWorld world,
      final LivingEntity shooter,
      final Hand hand,
      final Vec3d muzzle,
      final ItemStack gun,
      final ItemStack round,
      final ResolvedGun resolved,
      final Vec3d aim,
      final float aimSpread) {
    final GunStats stats = resolved.stats();
    final float spread =
        Math.max(aimSpread, Unsteadiness.spread(shooter, stats, Aims.share(shooter)));
    final Optional<ProjectileEntity> launched =
        GunEvents.LAUNCH
            .invoker()
            .launched(new GunEvents.Launch(shooter, hand, gun, round.copyWithCount(1), stats));
    if (launched.isPresent()) {
      final ProjectileEntity projectile = launched.get();
      projectile.setOwner(shooter);
      projectile.setPosition(shooter.getX(), shooter.getEyeY() - EYE_DROP, shooter.getZ());
      projectile.setVelocity(aim.x, aim.y, aim.z, (float) stats.get(GunStat.SPEED), spread);
      world.spawnEntity(projectile);
      return projectile;
    }
    if (stats.integer(GunStat.PELLETS) > 1) {
      return Volley.fire(world, shooter, muzzle, gun, round, resolved, aim, spread);
    }
    final BulletEntity bullet =
        new BulletEntity(world, shooter, round, gun, Flight.of(stats, resolved.effects()));
    bullet.leaves(muzzle);
    bullet.setVelocity(aim.x, aim.y, aim.z, (float) stats.get(GunStat.SPEED), spread);
    world.spawnEntity(bullet);
    return bullet;
  }

  private static void kick(final LivingEntity shooter, final Vec3d aim, final GunStats stats) {
    final double pushBack = stats.get(GunStat.PUSH_BACK);
    if (pushBack > 0.0) {
      shooter.addVelocity(Shove.along(aim.negate(), pushBack));
      shooter.velocityModified = true;
    }
    if (shooter instanceof ServerPlayerEntity player) {
      GunNetworking.recoil(
          player,
          RecoilKick.of(
              stats.get(GunStat.RECOIL),
              stats.get(GunStat.SIDE_RECOIL),
              stats.get(GunStat.SNEAK_RECOIL),
              player.isSneaking(),
              player.getRandom().nextDouble()),
          stats.integer(GunStat.RECOIL_SETTLE_TICKS),
          Blooms.current(player, stats));
      Shakes.shot(player, stats);
    }
  }

  private static void report(
      final ServerWorld world,
      final LivingEntity shooter,
      final Hand hand,
      final Vec3d muzzle,
      final GunSpec spec,
      final GunStats stats) {
    GunNoise.shot(shooter, muzzle, spec.sounds(), stats);
    final double width = stats.get(GunStat.FLASH_WIDTH);
    MuzzleFlashes.flash(world, shooter, hand, muzzle, spec.looks(), stats);
    final int puffs = stats.integer(GunStat.SMOKE);
    burst(world, ParticleTypes.LAVA, muzzle, MuzzleFlashes.sparks(stats), width, width, 0.0);
    burst(world, ParticleTypes.LARGE_SMOKE, muzzle, puffs, width * 3.0, width * 2.0, PUFF_SPEED);
    burst(world, ParticleTypes.POOF, muzzle, puffs, width * 2.0, width * 2.0, PUFF_SPEED * 2.0);
  }

  private static void burst(
      final ServerWorld world,
      final ParticleEffect particle,
      final Vec3d at,
      final int count,
      final double width,
      final double height,
      final double speed) {
    if (count > 0) {
      world.spawnParticles(particle, at.x, at.y, at.z, count, width, height, width, speed);
    }
  }
}
