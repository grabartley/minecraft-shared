package com.grahambartley.shared.guns.rule;

import net.minecraft.util.math.Vec3d;

public final class Shove {

  static final double GROUND_DRAG = 0.546;
  static final double AIR_DRAG = 0.91;
  static final double GRAVITY = 0.08;
  static final double FALL_DRAG = 0.98;
  static final double STOPPED = 1.0E-4;
  static final int MOST_TICKS = 400;

  private Shove() {}

  public static double speed(final double blocks) {
    return Math.max(0.0, blocks) * (1.0 - GROUND_DRAG);
  }

  public static double speed(final double blocks, final double lift) {
    return Math.max(0.0, blocks) / travelled(lift);
  }

  public static Vec3d along(final Vec3d heading, final double blocks) {
    return flat(heading).multiply(speed(blocks));
  }

  public static Vec3d launched(final Vec3d heading, final double blocks, final double lift) {
    return flat(heading).multiply(speed(blocks, lift)).add(0.0, lift, 0.0);
  }

  static double travelled(final double lift) {
    double distance = 0.0;
    double horizontal = 1.0;
    double height = 0.0;
    double rise = lift;
    boolean flying = lift > 0.0;
    boolean grounded = true;
    for (int tick = 0; tick < MOST_TICKS && horizontal > STOPPED; tick++) {
      distance += horizontal;
      final double drag = grounded ? GROUND_DRAG : AIR_DRAG;
      if (flying) {
        height += rise;
        rise = (rise - GRAVITY) * FALL_DRAG;
        flying = height > 0.0;
      }
      grounded = !flying;
      horizontal *= drag;
    }
    return distance;
  }

  private static Vec3d flat(final Vec3d heading) {
    final Vec3d level = new Vec3d(heading.x, 0.0, heading.z);
    return level.lengthSquared() < 1.0E-8 ? Vec3d.ZERO : level.normalize();
  }
}
