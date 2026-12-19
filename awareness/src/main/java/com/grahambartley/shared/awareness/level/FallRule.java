package com.grahambartley.shared.awareness.level;

public record FallRule(int quietTicks, double fallPerTick) {

  public static final int TICKS_PER_SECOND = 20;

  public FallRule {
    if (quietTicks < 0) {
      throw new IllegalArgumentException("Quiet ticks must not be negative: " + quietTicks);
    }
    if (!(fallPerTick > 0.0) || !Double.isFinite(fallPerTick)) {
      throw new IllegalArgumentException("Fall per tick must be above 0: " + fallPerTick);
    }
  }

  public static FallRule of(final int quietTicks, final double fallPerSecond) {
    return new FallRule(quietTicks, fallPerSecond / TICKS_PER_SECOND);
  }
}
