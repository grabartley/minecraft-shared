package com.grahambartley.shared.awareness.client.look;

import com.grahambartley.shared.awareness.level.AwarenessLevel;

public final class MarkerLook {

  public static final int WIDTH = 9;
  public static final int HEIGHT = 12;
  public static final int FILL_TOP = 1;
  public static final int FILL_ROWS = 9;
  public static final float SIZE = 1.5F;
  public static final float POP_FROM = 1.5F;
  public static final float POP_TICKS = 4.0F;
  public static final double HEAD_GAP = 0.6;
  public static final double RANGE = 32.0;

  private MarkerLook() {}

  public static int fillRows(final int value) {
    if (value <= 0) {
      return 0;
    }
    return Math.min(FILL_ROWS, (int) Math.ceil(FILL_ROWS * value / AwarenessLevel.MAX));
  }

  public static float drawScale(final double guiScale) {
    return (float) (Math.max(1L, Math.round(guiScale * SIZE)) / guiScale);
  }

  public static float popScale(final float ticksSinceAlert) {
    if (ticksSinceAlert < 0.0F) {
      return 1.0F;
    }
    return POP_FROM - (POP_FROM - 1.0F) * EasedValue.easeOut(ticksSinceAlert / POP_TICKS);
  }
}
