package com.grahambartley.shared.journal.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.OptionalInt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PlateStyleTest {

  @Test
  @DisplayName("art as drawn is untinted, on the bare page, in the book's frame")
  void asDrawn() {
    assertEquals(new PlateStyle(0xFFFFFF, OptionalInt.empty(), true), PlateStyle.AS_DRAWN);
  }

  @Test
  @DisplayName("ink, paper and frame are each set without changing the others")
  void parts() {
    assertEquals(
        new PlateStyle(0x112233, OptionalInt.of(0x445566), false),
        PlateStyle.ink(0x112233).onPaper(0x445566).unframed());
    assertEquals(
        new PlateStyle(0x112233, OptionalInt.of(0x445566), true),
        PlateStyle.ink(0x112233).onPaper(0x445566));
  }
}
