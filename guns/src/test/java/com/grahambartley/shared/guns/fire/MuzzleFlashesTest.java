package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MuzzleFlashesTest {

  @ParameterizedTest(name = "flash {0}, suppressed {1}: seen {2}")
  @CsvSource({"1, 0, true", "0, 0, false", "1, 1, false", "0, 1, false"})
  @DisplayName("a flash hider or a suppressor hides the flash")
  void seen(final double flash, final double suppressed, final boolean seen) {
    assertEquals(
        seen,
        MuzzleFlashes.seen(
            new GunStats(Map.of(GunStat.FLASH, flash, GunStat.SUPPRESSED, suppressed))));
  }
}
