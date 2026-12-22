package com.grahambartley.shared.guns.rule;

public final class Steadiness {

  static final double STILL_SPEED = 0.01;

  private Steadiness() {}

  public static boolean moving(final double horizontalSpeed) {
    return horizontalSpeed > STILL_SPEED;
  }

  public static boolean shaken(
      final boolean onGround, final int ticksSinceHurt, final int shakenTicks) {
    return !onGround || ticksSinceHurt < shakenTicks;
  }

  public static double shakenShare(final long ticksSettled, final int settleTicks) {
    if (ticksSettled <= 0) {
      return 1.0;
    }
    return settleTicks <= 0 ? 0.0 : Math.max(0.0, 1.0 - ticksSettled / (double) settleTicks);
  }

  public static double hip(final double hip, final double moving, final double movedShare) {
    return between(hip, moving, movedShare);
  }

  public static double aimed(
      final double aimed,
      final double hip,
      final double moving,
      final boolean walking,
      final double shakenShare) {
    final double still = walking ? Math.max(aimed, Math.min(2.0 * aimed, hip)) : aimed;
    return between(still, moving, shakenShare);
  }

  public static float spread(final double hip, final double aimed, final double aimShare) {
    return (float) between(hip, aimed, aimShare);
  }

  private static double between(final double from, final double to, final double share) {
    return from + (to - from) * Math.clamp(share, 0.0, 1.0);
  }
}
