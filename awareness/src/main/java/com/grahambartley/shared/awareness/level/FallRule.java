package com.grahambartley.shared.awareness.level;

import net.minecraft.SharedConstants;

public record FallRule(int quietTicks, double fallPerTick) {

  public FallRule {
    if (quietTicks < 0) {
      throw new IllegalArgumentException("Quiet ticks must not be negative: " + quietTicks);
    }
    if (!(fallPerTick > 0.0) || !Double.isFinite(fallPerTick)) {
      throw new IllegalArgumentException("Fall per tick must be above 0: " + fallPerTick);
    }
  }

  public static FallRule of(final int quietTicks, final double fallPerSecond) {
    return new FallRule(quietTicks, fallPerSecond / SharedConstants.TICKS_PER_SECOND);
  }
}
