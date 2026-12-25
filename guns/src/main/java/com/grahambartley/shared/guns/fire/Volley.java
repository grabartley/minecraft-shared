package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.FeelSounds;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.rule.HitMark;
import com.grahambartley.shared.guns.rule.HitZone;
import com.grahambartley.shared.guns.rule.Muzzle;
import com.grahambartley.shared.guns.rule.PelletCone;
import com.grahambartley.shared.guns.rule.Shove;
import com.grahambartley.shared.guns.rule.VolleyHits;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

public final class Volley {

  static final double ENTRY_BACKSET = 0.05;
  static final Impacts.Chips CHIPS = new Impacts.Chips(2, 0.02, 0.05);

  private Volley() {}

  @Nullable
  public static BulletEntity fire(
      final ServerWorld world,
      final LivingEntity shooter,
      final MuzzlePoints muzzle,
      final ItemStack gun,
      final ItemStack round,
      final ResolvedGun resolved,
      final Vec3d aim,
      final float spread) {
    final Vec3d eye = shooter.getEyePos();
    final GunStats stats = resolved.stats();
    final Flight flight = Flight.of(stats, resolved.effects());
    final List<Vec3d> ends = new ArrayList<>();
    final List<BlockHitResult> stopped = new ArrayList<>();
    final VolleyHits<Entity> hits = new VolleyHits<>();
    final FeelSounds sounds = resolved.spec().sounds().feel();
    final Impacts impacts = new Impacts(world, sounds, CHIPS);
    for (int pellet = 0; pellet < stats.integer(GunStat.PELLETS); pellet++) {
      final Vec3d heading =
          PelletCone.pellet(
              aim,
              PelletCone.halfAngle(stats.get(GunStat.CONE), spread),
              shooter.getRandom().nextDouble(),
              shooter.getRandom().nextDouble());
      ends.add(fly(world, shooter, eye, heading, flight, hits, stopped, impacts));
    }
    resolved
        .effects()
        .tracer()
        .ifPresent(
            tracer ->
                GunNetworking.tracer(
                    world,
                    viewer -> Muzzle.towards(eye, muzzle.seenBy(viewer), nearest(eye, ends)),
                    ends,
                    tracer));
    final NearMisses misses = new NearMisses();
    misses.leaveOut(shooter);
    hits.struck().forEach(struck -> misses.leaveOut(struck.target()));
    misses.passed(world, sounds.nearMiss(), eye, ends, false);
    final double speed = stats.get(GunStat.SPEED);
    Optional<HitMark> mark = Optional.empty();
    BulletEntity first = null;
    for (final VolleyHits.Struck<Entity> struck : hits.struck()) {
      final Vec3d heading = struck.first().subtract(eye).normalize();
      final BulletEntity shot = new BulletEntity(world, shooter, round, gun, flight);
      shot.from(struck.first().subtract(heading.multiply(ENTRY_BACKSET)), heading.multiply(speed));
      if (first == null) {
        first = shot;
      }
      final boolean knocks = struck.knocks(stats.integer(GunStat.KNOCKBACK_PELLETS));
      shot.strike(struck, knocks);
      mark = HitMark.strongest(mark, shot.mark());
      if (knocks
          && stats.get(GunStat.KNOCKBACK) > 0.0
          && struck.target() instanceof LivingEntity living
          && living.isAlive()) {
        knock(living, struck.first().subtract(eye), stats.get(GunStat.KNOCKBACK));
      }
    }
    mark.ifPresent(strongest -> HitMarks.show(shooter, strongest, sounds));
    final ItemStack fired = gun.copy();
    final ItemStack shot = round.copyWithCount(1);
    if (resolved.effects().tracer().isPresent()) {
      ends.forEach(
          end ->
              GunEvents.TRACER
                  .invoker()
                  .flew(new GunEvents.Tracer(shooter, fired, shot, eye, end)));
    }
    stopped.forEach(
        hit ->
            GunEvents.BLOCK_HIT
                .invoker()
                .stopped(new GunEvents.BlockHit(shooter, hit, eye, fired, shot)));
    return first;
  }

  static Vec3d nearest(final Vec3d eye, final List<Vec3d> ends) {
    return ends.stream().min(Comparator.comparingDouble(eye::squaredDistanceTo)).orElse(eye);
  }

  private static Vec3d fly(
      final ServerWorld world,
      final LivingEntity shooter,
      final Vec3d eye,
      final Vec3d heading,
      final Flight flight,
      final VolleyHits<Entity> hits,
      final List<BlockHitResult> stopped,
      final Impacts impacts) {
    final Vec3d end = eye.add(heading.multiply(flight.spentRange()));
    final Penetrating.Cast cast =
        Penetrating.cast(
            world,
            new RaycastContext(
                eye,
                end,
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                shooter),
            flight.penetration(),
            Set.of());
    final BlockHitResult block = cast.hit();
    final EntityHitResult entity = Rays.firstEntity(shooter, eye, Rays.stop(block, end));
    final double reach = entity == null ? Double.MAX_VALUE : eye.distanceTo(entity.getPos());
    final List<Penetrating.Pass> passed = Penetrating.before(cast.passes(), eye, reach);
    for (final Penetrating.Pass pass : passed) {
      impacts.block(pass.pos(), pass.at(), eye);
    }
    if (entity != null) {
      final Entity struck = entity.getEntity();
      final boolean head =
          struck instanceof LivingEntity && HitZone.head(struck.getBoundingBox(), entity.getPos());
      hits.land(
          struck,
          flight.throughBlocks(flight.onPart(flight.blow(reach), head), passed.size()),
          entity.getPos(),
          head);
      impacts.water(eye, entity.getPos());
      return entity.getPos();
    }
    if (block.getType() != HitResult.Type.MISS) {
      impacts.block(block.getBlockPos(), block.getPos(), eye);
      stopped.add(block);
    }
    impacts.water(eye, Rays.stop(block, end));
    return Rays.stop(block, end);
  }

  private static void knock(final LivingEntity target, final Vec3d heading, final double blocks) {
    final double resisted =
        Math.max(
            0.0, 1.0 - target.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE));
    final double lift = Math.max(0.0, target.getVelocity().y);
    final Vec3d shove = Shove.launched(heading, blocks * resisted, lift);
    target.setVelocity(shove.x, target.getVelocity().y, shove.z);
    target.velocityModified = true;
  }
}
