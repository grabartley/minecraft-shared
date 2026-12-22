package com.grahambartley.shared.guns.rule;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.Vec3d;

public final class Segment {

  private Segment() {}

  public static double distance(final Vec3d point, final Vec3d from, final Vec3d to) {
    final Vec3d along = to.subtract(from);
    final double length = along.lengthSquared();
    final double share =
        length == 0.0 ? 0.0 : Math.clamp(point.subtract(from).dotProduct(along) / length, 0.0, 1.0);
    return point.distanceTo(from.lerp(to, share));
  }

  public static List<Vec3d> points(final Vec3d from, final Vec3d to, final double step) {
    final int parts = Math.max(1, (int) Math.ceil(from.distanceTo(to) / step));
    final List<Vec3d> points = new ArrayList<>();
    for (int part = 0; part <= parts; part++) {
      points.add(from.lerp(to, (double) part / parts));
    }
    return points;
  }
}
