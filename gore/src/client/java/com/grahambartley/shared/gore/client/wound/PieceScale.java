package com.grahambartley.shared.gore.client.wound;

public record PieceScale(float width, float height) {

  public static final PieceScale ONE = new PieceScale(1.0F, 1.0F);

  public static PieceScale uniform(final float scale) {
    return new PieceScale(scale, scale);
  }

  public PieceScale times(final float scale) {
    return new PieceScale(width * scale, height * scale);
  }
}
