package com.grahambartley.shared.guns.rule;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class NearMiss {

  public static final double WITHIN = 2.0;

  static final double WORTH_CHECKING = WITHIN + 0.5;

  private NearMiss() {}

  public static Optional<Vec3d> heardAt(final Box body, final Vec3d from, final List<Vec3d> ends) {
    final Box around = body.expand(WORTH_CHECKING);
    return ends.stream()
        .filter(end -> around.intersects(new Box(from, end)))
        .map(end -> Segment.nearest(body, from, end))
        .min(Comparator.comparingDouble(body::squaredMagnitude))
        .filter(at -> body.squaredMagnitude(at) <= WITHIN * WITHIN);
  }

  public static boolean comesCloser(final Vec3d at, final Vec3d end, final boolean fliesOn) {
    return fliesOn && at.squaredDistanceTo(end) < 1.0E-6;
  }
}
