package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FoulingTest {

  @ParameterizedTest(name = "{0} clean and {1} fouled shots, wear {2}: {3}")
  @CsvSource({
    "10, 8, 0, CLEAN",
    "10, 8, 10, CLEAN",
    "10, 8, 11, FOULED",
    "10, 8, 18, FOULED",
    "10, 8, 19, CHOKED",
    "60, 0, 60, CLEAN",
    "60, 0, 61, CHOKED"
  })
  @DisplayName(
      "a gun fouls once its clean shots are spent and chokes once its fouled shots are too")
  void fouling(final int clean, final int fouled, final int wear, final Fouling fouling) {
    final GunStats stats =
        GunStats.DEFAULTS.with(GunStat.CLEAN_SHOTS, clean).with(GunStat.FOULED_SHOTS, fouled);
    assertEquals(fouling, Fouling.of(stats, wear));
  }
}
