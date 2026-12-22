package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class GunStatTest {

  @ParameterizedTest
  @EnumSource(GunStat.class)
  @DisplayName("every stat is found by its own key, and its default sits inside its limits")
  void keysAndLimits(final GunStat stat) {
    assertEquals(Optional.of(stat), GunStat.byKey(stat.key()));
    assertTrue(stat.min() <= stat.defaultValue() && stat.defaultValue() <= stat.max());
    assertEquals(stat.key().toLowerCase(), stat.key());
  }

  @Test
  @DisplayName("every key is unique and an unknown key finds nothing")
  void unique() {
    assertEquals(
        GunStat.values().length,
        Arrays.stream(GunStat.values()).map(GunStat::key).distinct().count());
    assertEquals(Optional.empty(), GunStat.byKey("bayonet"));
  }

  @Test
  @DisplayName(
      "the old steady spread key now sets the aimed and hip spread, and other keys rename nothing")
  void renamed() {
    assertEquals(
        List.of(GunStat.AIMED_SPREAD, GunStat.HIP_SPREAD), GunStat.renamedTo("steady_spread"));
    assertEquals(List.of(), GunStat.renamedTo("damage"));
    assertEquals(Optional.empty(), GunStat.byKey("steady_spread"));
  }

  @Test
  @DisplayName("the old magazine scale key is known as removed, and other keys are not")
  void removed() {
    assertTrue(GunStat.removed("magazine_scale"));
    assertFalse(GunStat.removed("capacity"));
    assertFalse(GunStat.removed("bayonet"));
  }

  @ParameterizedTest(name = "{0} of {1}: {2}")
  @CsvSource({
    "PELLETS, 0, 1",
    "PELLETS, 100, 64",
    "PELLETS, 10, 10",
    "DAMAGE, -5, 0",
    "FLASH, 3, 1",
    "SPEED, NaN, 5"
  })
  @DisplayName("a value is kept inside the stat's limits, and a missing number falls back")
  void clamp(final GunStat stat, final double value, final double clamped) {
    assertEquals(clamped, stat.clamp(value), 1.0E-9);
  }
}
