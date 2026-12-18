package com.grahambartley.shared.gore.client.wound;

public final class PieceEnd {

  static final double LOWEST_FALL = 64.0;

  private PieceEnd() {}

  public static boolean gone(
      final PieceLife life, final double y, final int bottomY, final boolean inFluid) {
    return life.over() || inFluid || y < bottomY - LOWEST_FALL;
  }

  public static double rest(final double floor, final float halfDepth, final float scale) {
    return floor + halfDepth * scale;
  }
}
