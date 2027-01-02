package com.grahambartley.shared.guns.rule;

import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Muzzle {

  public static final double REACH = 1.1;
  static final double DROP = 0.35;
  static final double AIMED_RISE = 0.2;
  static final double LYING_EYES = 0.4;
  static final double LYING_BARREL = 0.6;
  static final double SIDE = 0.35;

  public enum Stance {
    UPRIGHT,
    CRAWLING,
    SWIMMING
  }

  private Muzzle() {}

  public static Vec3d offset(
      final float pitch,
      final float yaw,
      final boolean rightArm,
      final Stance stance,
      final double aimed) {
    return Vec3d.fromPolar(pitch, yaw)
        .multiply(REACH)
        .add(rise(pitch, yaw, stance))
        .add(0.0, AIMED_RISE * aimed, 0.0)
        .add(right(yaw).multiply((rightArm ? SIDE : -SIDE) * (1.0 - aimed)));
  }

  private static Vec3d rise(final float pitch, final float yaw, final Stance stance) {
    return switch (stance) {
      case UPRIGHT -> new Vec3d(0.0, -DROP, 0.0);
      case CRAWLING -> new Vec3d(0.0, LYING_BARREL - LYING_EYES, 0.0);
      case SWIMMING ->
          Vec3d.fromPolar(pitch - 90.0F, yaw).multiply(LYING_BARREL).add(0.0, -LYING_EYES, 0.0);
    };
  }

  public static Vec3d right(final float yaw) {
    final float radians = yaw * MathHelper.RADIANS_PER_DEGREE;
    return new Vec3d(-MathHelper.cos(radians), 0.0, -MathHelper.sin(radians));
  }

  public static Vec3d towards(final Vec3d eye, final Vec3d muzzle, final Vec3d end) {
    return eye.lerp(muzzle, Math.min(1.0, eye.distanceTo(end) / (2.0 * REACH)));
  }

  public static boolean rightArm(final Arm mainArm, final Hand hand) {
    return (hand == Hand.MAIN_HAND) == (mainArm == Arm.RIGHT);
  }
}
