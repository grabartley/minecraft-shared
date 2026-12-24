package com.grahambartley.shared.grapple.pull;

public final class PullSpeed {

  public static final int OVERRUN_GRACE_TICKS = 20;
  public static final int LONGEST_PULL_TICKS = 20 * 60;

  private PullSpeed() {}

  public static double at(final int pulledTicks, final double topSpeed, final double acceleration) {
    if (topSpeed <= 0.0 || acceleration <= 0.0) {
      return 0.0;
    }
    return Math.min(topSpeed, acceleration * (Math.max(0, pulledTicks) + 1));
  }

  public static int ticksAllowed(
      final double distance, final double topSpeed, final double acceleration) {
    if (topSpeed <= 0.0 || acceleration <= 0.0) {
      return OVERRUN_GRACE_TICKS;
    }
    double remaining = distance;
    int ticks = 0;
    while (remaining > 0.0 && ticks < LONGEST_PULL_TICKS) {
      remaining -= at(ticks, topSpeed, acceleration);
      ticks++;
    }
    return ticks + OVERRUN_GRACE_TICKS;
  }
}
