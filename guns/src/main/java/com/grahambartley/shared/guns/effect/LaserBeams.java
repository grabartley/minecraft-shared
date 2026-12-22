package com.grahambartley.shared.guns.effect;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.rule.Segment;
import com.grahambartley.shared.guns.rule.Sight;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class LaserBeams {

  static final int EVENT_TICKS = 5;
  static final double VIEW_HALF_ANGLE = 60.0;
  static final double SIGHT_STEP = 4.0;
  static final double ON_THE_SPOT = 0.1;

  private LaserBeams() {}

  public static boolean shown(final LivingEntity holder) {
    return holder.isAlive() && !holder.isSpectator() && !holder.isSprinting();
  }

  static void tick(final LivingEntity holder, final Hand hand, final GunEffects.Laser laser) {
    if (holder.age % EVENT_TICKS != 0 || !shown(holder)) {
      return;
    }
    final Beam beam = Beam.first(holder, hand, laser.range(), 1.0F);
    final List<LivingEntity> watchers =
        Creatures.near(
            holder,
            new Box(beam.from(), beam.to()).expand(laser.seenFrom()),
            living -> sees(living, beam, laser.seenFrom()));
    GunEvents.BEAM
        .invoker()
        .shone(
            new GunEvents.Beam(
                holder,
                hand,
                holder.getStackInHand(hand),
                beam.from(),
                beam.to(),
                beam.target(),
                watchers));
  }

  private static boolean sees(final LivingEntity watcher, final Beam beam, final double range) {
    final Vec3d eye = watcher.getEyePos();
    if (Segment.distance(eye, beam.from(), beam.to()) > range) {
      return false;
    }
    final Vec3d look = watcher.getRotationVec(1.0F);
    return Segment.points(beam.from(), beam.to(), SIGHT_STEP).stream()
        .filter(point -> point.isInRange(eye, range))
        .filter(point -> Sight.within(look, point.subtract(eye), VIEW_HALF_ANGLE))
        .anyMatch(point -> clear(watcher, eye, point));
  }

  static boolean clear(final LivingEntity viewer, final Vec3d eye, final Vec3d point) {
    final BlockHitResult hit = Beam.sightline(viewer, eye, point);
    return hit.getType() == HitResult.Type.MISS || hit.getPos().isInRange(point, ON_THE_SPOT);
  }
}
