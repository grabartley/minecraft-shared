package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GunCrosshairTest {

  @ParameterizedTest(name = "spread {0} at fov {1} on a {2} high screen: {3}")
  @CsvSource({
    "0, 70, 240, 2",
    "1, 70, 240, 5",
    "3, 70, 240, 11",
    "6, 70, 240, 20",
    "3, 35, 240, 22",
    "3, 70, 480, 20",
    "35, 70, 240, 122",
    "-1, 70, 240, 2"
  })
  @DisplayName("the crosshair opens to where the widest shot can land, and never closes shut")
  void gap(final double spread, final double fov, final int height, final int pixels) {
    assertEquals(pixels, GunCrosshair.gap(spread, fov, height));
  }
}
