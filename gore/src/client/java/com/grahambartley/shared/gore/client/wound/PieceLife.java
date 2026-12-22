package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.client.api.PieceFate;

public record PieceLife(float alpha, float scale, boolean crumbling, boolean over) {

  static final int FADING_TICKS = 1200;
  static final int FADE_TICKS = 40;
  static final int CRUMBLING_TICKS = 60;
  static final int CRUMBLE_TICKS = 20;

  public static PieceLife at(final int age, final PieceFate fate) {
    if (fate == PieceFate.CRUMBLES) {
      if (age < CRUMBLING_TICKS) {
        return new PieceLife(1.0F, 1.0F, false, false);
      }
      final float left = 1.0F - (age - CRUMBLING_TICKS) / (float) CRUMBLE_TICKS;
      return left <= 0.0F
          ? new PieceLife(0.0F, 0.0F, false, true)
          : new PieceLife(1.0F, left, true, false);
    }
    if (age >= FADING_TICKS) {
      return new PieceLife(0.0F, 1.0F, false, true);
    }
    final int fadeFrom = FADING_TICKS - FADE_TICKS;
    return new PieceLife(
        age < fadeFrom ? 1.0F : (FADING_TICKS - age) / (float) FADE_TICKS, 1.0F, false, false);
  }
}
