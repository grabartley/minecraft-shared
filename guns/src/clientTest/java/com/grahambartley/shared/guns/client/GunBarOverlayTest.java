package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GunBarOverlayTest {

  @ParameterizedTest(name = "charge {0} of {1}: {2} marks")
  @CsvSource({
    "0, 20, 0",
    "1, 20, 1",
    "4, 20, 1",
    "5, 20, 2",
    "20, 20, 5",
    "30, 20, 5",
    "3, 0, 0",
    "-1, 20, 0",
    "1, 10, 1",
    "10, 10, 5"
  })
  @DisplayName("a charge shows up to five marks, rounded up so any charge shows one")
  void marks(final int charge, final int shots, final int marks) {
    assertEquals(marks, GunBarOverlay.marks(charge, shots));
  }

  @ParameterizedTest(name = "share {0}: {1} pixels")
  @CsvSource({"0.0, 0", "0.5, 7", "1.0, 13", "2.0, 13", "-1.0, 0"})
  @DisplayName("the wear bar is as wide as the share of wear, within the durability bar")
  void wornWidth(final double share, final int width) {
    assertEquals(width, GunBarOverlay.wornWidth(share));
  }
}
