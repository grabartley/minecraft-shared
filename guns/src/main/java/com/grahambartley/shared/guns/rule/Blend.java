package com.grahambartley.shared.guns.rule;

public final class Blend {

  private Blend() {}

  public static double between(final double from, final double to, final double share) {
    return from + (to - from) * Math.clamp(share, 0.0, 1.0);
  }
}
