package com.grahambartley.shared.guns.rule;

import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Muzzle {

  static final double REACH = 1.1;
  static final double DROP = 0.35;
  static final double SIDE = 0.35;

  private Muzzle() {}

  public static Vec3d offset(final Vec3d facing, final float yaw, final boolean rightArm) {
    final float radians = yaw * MathHelper.RADIANS_PER_DEGREE;
    final Vec3d right = new Vec3d(-MathHelper.cos(radians), 0.0, -MathHelper.sin(radians));
    return facing.multiply(REACH).add(0.0, -DROP, 0.0).add(right.multiply(rightArm ? SIDE : -SIDE));
  }

  public static Vec3d towards(final Vec3d eye, final Vec3d muzzle, final Vec3d end) {
    return eye.lerp(muzzle, Math.min(1.0, eye.distanceTo(end) / (2.0 * REACH)));
  }

  public static boolean rightArm(final Arm mainArm, final Hand hand) {
    return (hand == Hand.MAIN_HAND) == (mainArm == Arm.RIGHT);
  }
}
