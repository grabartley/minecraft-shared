package com.grahambartley.shared.skills.client.bar;

import com.grahambartley.shared.skills.client.api.PowerBarLook;
import com.grahambartley.shared.skills.client.api.PowerBarSpot;

record SubtitleCorner(int right, int bottom) {

  static final int VANILLA_BOTTOM = 30;
  static final int GAP = 3;
  static final int WIDEST = 160;
  static final int TALLEST = 80;

  static SubtitleCorner beside(
      final PowerBarSpot spot,
      final int slots,
      final boolean pageSign,
      final int screenWidth,
      final int screenHeight) {
    final int end = spot.x() + (spot.across() ? slots : 1) * PowerBarLook.SLOT_SIZE;
    final int foot = spot.y() + (spot.across() ? 1 : slots) * PowerBarLook.SLOT_SIZE;
    if (end <= screenWidth - WIDEST || foot <= screenHeight - TALLEST) {
      return new SubtitleCorner(screenWidth, screenHeight);
    }
    if (!spot.across()) {
      return new SubtitleCorner(Math.min(screenWidth, spot.x()), screenHeight);
    }
    final int top = pageSign ? PowerBarPainter.signY(spot) : spot.y();
    return new SubtitleCorner(screenWidth, Math.min(screenHeight, top - GAP + VANILLA_BOTTOM));
  }
}
