package com.grahambartley.shared.guns.rule;

import net.minecraft.util.math.Vec3d;

public final class PelletCone {

  private PelletCone() {}

  public static double halfAngle(final double cone, final double spread) {
    return cone + Math.max(0.0, spread);
  }

  public static Vec3d pellet(
      final Vec3d aim, final double halfAngleDegrees, final double spread, final double turn) {
    final Vec3d forward = aim.normalize();
    final double cosMax = Math.cos(Math.toRadians(halfAngleDegrees));
    final double cos = 1.0 - Math.clamp(spread, 0.0, 1.0) * (1.0 - cosMax);
    final double sin = Math.sqrt(Math.max(0.0, 1.0 - cos * cos));
    final double around = 2.0 * Math.PI * turn;
    final Vec3d side = perpendicular(forward);
    final Vec3d up = forward.crossProduct(side);
    return forward
        .multiply(cos)
        .add(side.multiply(sin * Math.cos(around)))
        .add(up.multiply(sin * Math.sin(around)))
        .normalize();
  }

  private static Vec3d perpendicular(final Vec3d forward) {
    final Vec3d helper =
        Math.abs(forward.y) < 0.99 ? new Vec3d(0.0, 1.0, 0.0) : new Vec3d(1.0, 0.0, 0.0);
    return forward.crossProduct(helper).normalize();
  }
}
