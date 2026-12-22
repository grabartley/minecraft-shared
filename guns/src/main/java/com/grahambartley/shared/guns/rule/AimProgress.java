package com.grahambartley.shared.guns.rule;

public final class AimProgress {

  static final double FOUR_TIMES = 4.0;
  static final double EIGHT_TIMES = 8.0;

  private AimProgress() {}

  public static int ticks(final int aimTicks, final double zoom) {
    if (zoom >= EIGHT_TIMES) {
      return aimTicks + 2;
    }
    return zoom >= FOUR_TIMES ? aimTicks + 1 : aimTicks;
  }

  public static int step(final int raised, final boolean raising, final int ticks) {
    if (ticks <= 0) {
      return raising ? 1 : 0;
    }
    return raising ? Math.min(raised + 1, ticks) : Math.max(Math.min(raised, ticks) - 1, 0);
  }

  public static double share(final int raised, final int ticks) {
    return ticks <= 0 ? (raised > 0 ? 1.0 : 0.0) : Math.clamp(raised / (double) ticks, 0.0, 1.0);
  }

  public static double zoom(final double zoom, final double share) {
    return 1.0 + (zoom - 1.0) * Math.clamp(share, 0.0, 1.0);
  }
}
