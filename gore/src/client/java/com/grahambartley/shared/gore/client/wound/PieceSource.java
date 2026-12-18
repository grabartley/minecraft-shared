package com.grahambartley.shared.gore.client.wound;

public enum PieceSource {
  RIG,
  VANILLA,
  NONE;

  public static PieceSource of(final boolean rigged, final boolean vanillaModel) {
    if (rigged) {
      return RIG;
    }
    return vanillaModel ? VANILLA : NONE;
  }
}
