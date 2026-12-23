package com.grahambartley.shared.guns.rule;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class Segment {

  static final int CUTS = 48;

  private Segment() {}

  public static Vec3d nearest(final Vec3d point, final Vec3d from, final Vec3d to) {
    final Vec3d along = to.subtract(from);
    final double length = along.lengthSquared();
    final double share =
        length == 0.0 ? 0.0 : Math.clamp(point.subtract(from).dotProduct(along) / length, 0.0, 1.0);
    return from.lerp(to, share);
  }

  public static Vec3d nearest(final Box body, final Vec3d from, final Vec3d to) {
    double low = 0.0;
    double high = 1.0;
    for (int cut = 0; cut < CUTS; cut++) {
      final double third = (high - low) / 3.0;
      if (body.squaredMagnitude(from.lerp(to, low + third))
          <= body.squaredMagnitude(from.lerp(to, high - third))) {
        high -= third;
      } else {
        low += third;
      }
    }
    final Vec3d within = from.lerp(to, (low + high) / 2.0);
    return body.squaredMagnitude(to) < body.squaredMagnitude(within) ? to : within;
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
