package com.grahambartley.shared.guns.client;

final class WispCurve {

  static final int TICKS = 10;
  static final float NARROWEST = 0.1F;
  static final float WIDEST = 0.25F;
  static final float MOST_OPAQUE = 0.4F;

  private WispCurve() {}

  static float width(final float age) {
    return NARROWEST + (WIDEST - NARROWEST) * share(age);
  }

  static float opacity(final float age) {
    final float share = share(age);
    return MOST_OPAQUE * (1.0F - share * share);
  }

  private static float share(final float age) {
    return Math.clamp(age / TICKS, 0.0F, 1.0F);
  }
}
