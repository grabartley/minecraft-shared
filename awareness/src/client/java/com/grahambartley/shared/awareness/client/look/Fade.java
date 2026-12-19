package com.grahambartley.shared.awareness.client.look;

public final class Fade {

  public static final int TICKS = 20;

  private Fade() {}

  public static float alpha(final long removedAt, final float now) {
    if (removedAt < 0) {
      return 1.0F;
    }
    return Math.clamp(1.0F - (now - removedAt) / TICKS, 0.0F, 1.0F);
  }

  public static boolean gone(final long removedAt, final long now) {
    return removedAt >= 0 && now - removedAt >= TICKS;
  }
}
