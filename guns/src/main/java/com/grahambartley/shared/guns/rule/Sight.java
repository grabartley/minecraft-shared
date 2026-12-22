package com.grahambartley.shared.guns.rule;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Sight {

  static final double EYES_HALF_WIDTH = 80.0;
  static final double EYES_HALF_HEIGHT = 60.0;

  private Sight() {}

  public static boolean within(final Vec3d look, final Vec3d toward, final double halfAngle) {
    return look.normalize().dotProduct(toward.normalize()) >= Math.cos(Math.toRadians(halfAngle));
  }

  public static boolean sees(final Vec3d look, final Vec3d toward) {
    return Math.abs(MathHelper.wrapDegrees(yaw(toward) - yaw(look))) <= EYES_HALF_WIDTH
        && Math.abs(pitch(toward) - pitch(look)) <= EYES_HALF_HEIGHT;
  }

  private static double yaw(final Vec3d direction) {
    return Math.toDegrees(Math.atan2(direction.z, direction.x));
  }

  private static double pitch(final Vec3d direction) {
    return Math.toDegrees(Math.atan2(direction.y, direction.horizontalLength()));
  }
}
