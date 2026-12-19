package com.grahambartley.shared.awareness.client.look;

import com.grahambartley.shared.awareness.level.AwarenessState;

public final class WedgeLook {

  public static final int AMBER = 0xF2C230;
  public static final int RED = 0xE5382B;
  public static final int WHITE = 0xFFFFFF;
  public static final float SEARCHING_FILL = 0.4F;
  public static final int FLASHES = 2;
  public static final float FLASH_HALF_TICKS = 5.0F;
  public static final int MAX_SHOWN = 8;

  private WedgeLook() {}

  public static int fillColour(final AwarenessState state) {
    return state == AwarenessState.ALERTED ? RED : AMBER;
  }

  public static float fillAlpha(final AwarenessState state) {
    return state == AwarenessState.SEARCHING ? SEARCHING_FILL : 1.0F;
  }

  public static boolean outlined(final AwarenessState state) {
    return state != AwarenessState.ALERTED;
  }

  public static float flashAlpha(final float ticksSinceAlert) {
    final float period = 2.0F * FLASH_HALF_TICKS;
    if (ticksSinceAlert < 0.0F || ticksSinceAlert >= FLASHES * period) {
      return 1.0F;
    }
    final float phase = (ticksSinceAlert % period) / period;
    return Math.abs(1.0F - 2.0F * phase);
  }

  public static int argb(final int rgb, final float alpha) {
    final int a = Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F);
    return (a << 24) | (rgb & 0xFFFFFF);
  }
}
