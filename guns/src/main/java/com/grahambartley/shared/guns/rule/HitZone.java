package com.grahambartley.shared.guns.rule;

import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class HitZone {

  public static final double HEAD_SHARE = 0.25;
  public static final double PROJECTILE_ENTITY_MARGIN = 0.3;

  private HitZone() {}

  public static Vec3d impact(final Box body, final Vec3d from, final Vec3d to) {
    return body.expand(PROJECTILE_ENTITY_MARGIN)
        .raycast(from, to)
        .map(point -> clamped(body, point))
        .orElseGet(() -> clamped(body, nearest(body, from, to)));
  }

  public static boolean head(final Box body, final Vec3d from, final Vec3d to) {
    if (body.contains(from)) {
      return head(body, from);
    }
    return body.raycast(from, to).map(point -> head(body, point)).orElse(false);
  }

  public static boolean head(final Box body, final Vec3d at) {
    final double tall = body.getLengthY();
    return tall > 0.0 && (at.y - body.minY) / tall >= 1.0 - HEAD_SHARE;
  }

  private static Vec3d nearest(final Box body, final Vec3d from, final Vec3d to) {
    final Vec3d line = to.subtract(from);
    final double length = line.lengthSquared();
    final double along =
        length == 0.0
            ? 0.0
            : MathHelper.clamp(body.getCenter().subtract(from).dotProduct(line) / length, 0.0, 1.0);
    return from.add(line.multiply(along));
  }

  private static Vec3d clamped(final Box body, final Vec3d point) {
    return new Vec3d(
        MathHelper.clamp(point.x, body.minX, body.maxX),
        MathHelper.clamp(point.y, body.minY, body.maxY),
        MathHelper.clamp(point.z, body.minZ, body.maxZ));
  }
}
