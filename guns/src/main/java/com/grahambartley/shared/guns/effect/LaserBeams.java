package com.grahambartley.shared.guns.effect;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.rule.Segment;
import com.grahambartley.shared.guns.rule.Sight;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class LaserBeams {

  static final double SIGHT_STEP = 4.0;

  private LaserBeams() {}

  public static boolean shown(final LivingEntity holder, final Hand hand) {
    return holder.isAlive()
        && !holder.isSpectator()
        && ResolvedGun.of(holder, hand, holder.getStackInHand(hand))
            .filter(gun -> !GunReadiness.lowered(holder, gun.stats()))
            .isPresent();
  }

  static void tick(final LivingEntity holder, final Hand hand, final GunEffects.Laser laser) {
    if (!HeldEffects.reports(holder) || !shown(holder, hand)) {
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
    final Vec3d nearest = Segment.nearest(eye, beam.from(), beam.to());
    if (!nearest.isInRange(eye, range)) {
      return false;
    }
    final Vec3d look = watcher.getRotationVec(1.0F);
    return Stream.concat(
            Stream.of(nearest), Segment.points(beam.from(), beam.to(), SIGHT_STEP).stream())
        .filter(point -> point.isInRange(eye, range))
        .filter(point -> Sight.sees(look, point.subtract(eye)))
        .anyMatch(point -> Beam.clear(watcher, eye, point));
  }
}
