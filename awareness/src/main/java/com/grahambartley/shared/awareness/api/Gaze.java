package com.grahambartley.shared.awareness.api;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public record Gaze(Vec3d eye, float yaw, float pitch) {

  public static Gaze of(final LivingEntity entity) {
    return new Gaze(entity.getEyePos(), entity.getHeadYaw(), entity.getPitch());
  }

  public double yawOffTo(final Vec3d point) {
    final double dx = point.x - eye.x;
    final double dz = point.z - eye.z;
    if (dx == 0.0 && dz == 0.0) {
      return 0.0;
    }
    final double toward = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
    return MathHelper.wrapDegrees(toward - yaw);
  }

  public double pitchOffTo(final Vec3d point) {
    final double dy = point.y - eye.y;
    final double across = Math.hypot(point.x - eye.x, point.z - eye.z);
    if (dy == 0.0 && across == 0.0) {
      return 0.0;
    }
    final double toward = -Math.toDegrees(Math.atan2(dy, across));
    return toward - pitch;
  }

  public Vec3d ahead(final float lookYaw) {
    final double radians = Math.toRadians(lookYaw);
    return eye.add(-Math.sin(radians), 0.0, Math.cos(radians));
  }
}
