package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.rule.HitZone;
import com.grahambartley.shared.guns.rule.PelletCone;
import com.grahambartley.shared.guns.rule.Shove;
import com.grahambartley.shared.guns.rule.VolleyHits;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

public final class Volley {

  static final double ENTRY_BACKSET = 0.05;
  static final int CHIPS = 2;
  static final double CHIP_SPREAD = 0.02;
  static final double CHIP_SPEED = 0.05;

  private Volley() {}

  @Nullable
  public static BulletEntity fire(
      final ServerWorld world,
      final LivingEntity shooter,
      final ItemStack gun,
      final ItemStack round,
      final Vec3d aim,
      final GunStats stats,
      final float spread) {
    final Vec3d eye = shooter.getEyePos();
    final Flight flight = Flight.of(stats);
    final VolleyHits<Entity> hits = new VolleyHits<>();
    for (int pellet = 0; pellet < stats.integer(GunStat.PELLETS); pellet++) {
      final Vec3d heading =
          PelletCone.pellet(
              aim,
              PelletCone.halfAngle(stats.get(GunStat.CONE), spread),
              shooter.getRandom().nextDouble(),
              shooter.getRandom().nextDouble());
      fly(world, shooter, eye, heading, flight, hits);
    }
    final double speed = stats.get(GunStat.SPEED);
    BulletEntity first = null;
    for (final VolleyHits.Struck<Entity> struck : hits.struck()) {
      final Vec3d heading = struck.first().subtract(eye).normalize();
      final BulletEntity shot = new BulletEntity(world, shooter, round, gun, flight);
      shot.from(struck.first().subtract(heading.multiply(ENTRY_BACKSET)), heading.multiply(speed));
      if (first == null) {
        first = shot;
      }
      final boolean knocks = struck.knocks(stats.integer(GunStat.KNOCKBACK_PELLETS));
      shot.strike(struck.target(), struck.first(), struck.damage(), struck.pellets(), knocks);
      if (knocks
          && stats.get(GunStat.KNOCKBACK) > 0.0
          && struck.target() instanceof LivingEntity living
          && living.isAlive()) {
        knock(living, struck.first().subtract(eye), stats.get(GunStat.KNOCKBACK));
      }
    }
    return first;
  }

  private static void fly(
      final ServerWorld world,
      final LivingEntity shooter,
      final Vec3d eye,
      final Vec3d heading,
      final Flight flight,
      final VolleyHits<Entity> hits) {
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
    final Vec3d stop = block.getType() == HitResult.Type.MISS ? end : block.getPos();
    final EntityHitResult entity =
        ProjectileUtil.raycast(
            shooter,
            eye,
            stop,
            new Box(eye, stop).expand(1.0),
            candidate ->
                candidate != shooter
                    && !candidate.isSpectator()
                    && candidate.canHit()
                    && !shooter.isConnectedThroughVehicle(candidate),
            eye.squaredDistanceTo(stop));
    final double reach = entity == null ? Double.MAX_VALUE : eye.distanceTo(entity.getPos());
    int passed = 0;
    for (final Penetrating.Pass pass : cast.passes()) {
      if (eye.distanceTo(pass.at()) < reach) {
        passed++;
        Penetrating.chip(world, pass.pos(), pass.at(), CHIPS, CHIP_SPREAD, CHIP_SPEED);
      }
    }
    if (entity != null) {
      final Entity struck = entity.getEntity();
      final boolean head =
          struck instanceof LivingEntity && HitZone.head(struck.getBoundingBox(), entity.getPos());
      hits.land(
          struck,
          flight.throughBlocks(flight.onPart(flight.blow(reach), head), passed),
          entity.getPos());
      return;
    }
    if (block.getType() != HitResult.Type.MISS) {
      Penetrating.chip(world, block.getBlockPos(), block.getPos(), CHIPS, CHIP_SPREAD, CHIP_SPEED);
    }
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
