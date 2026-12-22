package com.grahambartley.shared.awareness.client.look;

import com.grahambartley.shared.awareness.level.AwarenessState;

public final class AwarenessColours {

  public static final int YELLOW = 0xFFD83A;
  public static final int ORANGE = 0xF28A1E;
  public static final int RED = 0xE5382B;
  public static final int WHITE = 0xFFFFFF;

  private AwarenessColours() {}

  public static int of(final AwarenessState state) {
    return switch (state) {
      case CALM, SUSPICIOUS -> YELLOW;
      case SEARCHING -> ORANGE;
      case ALERTED -> RED;
    };
  }

  public static float red(final int rgb) {
    return channel(rgb, 16);
  }

  public static float green(final int rgb) {
    return channel(rgb, 8);
  }

  public static float blue(final int rgb) {
    return channel(rgb, 0);
  }

  private static float channel(final int rgb, final int shift) {
    return ((rgb >> shift) & 0xFF) / 255.0F;
  }
}
