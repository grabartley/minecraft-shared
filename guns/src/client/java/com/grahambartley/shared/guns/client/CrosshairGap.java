package com.grahambartley.shared.guns.client;

final class CrosshairGap {

  static final int MIN_GAP = 2;

  private CrosshairGap() {}

  static int pixels(final double spreadDegrees, final double fovDegrees, final int screenHeight) {
    final double spread = Math.toRadians(Math.clamp(spreadDegrees, 0.0, 89.0));
    final double halfView = Math.toRadians(Math.clamp(fovDegrees, 1.0, 179.0) / 2.0);
    return MIN_GAP + (int) Math.round(Math.tan(spread) / Math.tan(halfView) * screenHeight / 2.0);
  }
}
