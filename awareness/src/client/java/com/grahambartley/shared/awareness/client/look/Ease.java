package com.grahambartley.shared.awareness.client.look;

public final class Ease {

  private Ease() {}

  public static float out(final float progress) {
    final float clamped = Math.clamp(progress, 0.0F, 1.0F);
    final float rest = 1.0F - clamped;
    return 1.0F - rest * rest * rest;
  }
}
