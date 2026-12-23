package com.grahambartley.shared.journal.client.api;

import java.util.OptionalInt;

public record PlateStyle(int ink, OptionalInt paper, boolean framed) {

  public static final PlateStyle AS_DRAWN = new PlateStyle(0xFFFFFF, OptionalInt.empty(), true);

  public static PlateStyle ink(final int color) {
    return new PlateStyle(color, OptionalInt.empty(), true);
  }

  public PlateStyle onPaper(final int color) {
    return new PlateStyle(ink, OptionalInt.of(color), framed);
  }

  public PlateStyle unframed() {
    return new PlateStyle(ink, paper, false);
  }
}
