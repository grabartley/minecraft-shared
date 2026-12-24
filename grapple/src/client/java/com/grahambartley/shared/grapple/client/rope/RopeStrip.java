package com.grahambartley.shared.grapple.client.rope;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

record RopeStrip(Vec3d from, Vec3d to) {

  private static final double NEARLY_VERTICAL = 0.99;

  double length() {
    return from.distanceTo(to);
  }

  int segments() {
    return Math.max(1, MathHelper.ceil(length()));
  }

  Vec3d point(final int segment) {
    return from.lerp(to, share(segment));
  }

  float alongTexture(final int segment) {
    return (float) (length() * share(segment));
  }

  Vec3d across() {
    final Vec3d along = to.subtract(from).normalize();
    final Vec3d reference =
        Math.abs(along.y) > NEARLY_VERTICAL ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
    return along.crossProduct(reference).normalize();
  }

  Vec3d upright() {
    return across().crossProduct(to.subtract(from).normalize());
  }

  private double share(final int segment) {
    return (double) segment / segments();
  }
}
