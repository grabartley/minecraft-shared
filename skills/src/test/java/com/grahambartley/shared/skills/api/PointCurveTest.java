package com.grahambartley.shared.skills.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PointCurveTest {

  @DisplayName("Each point costs a set percent more than the one before, rounded")
  @ParameterizedTest(name = "first {0}, rise {1}%, after {2} points: {3}")
  @CsvSource({
    "200, 1, 0, 200",
    "200, 1, 1, 202",
    "200, 1, 2, 204",
    "200, 1, 3, 206",
    "200, 1, 10, 221",
    "100, 50, 2, 225",
    "3, 10, 1, 3",
    "3, 10, 2, 4",
    "10, 0, 500, 10",
    "1, 0, 0, 1",
    "10, 0, -4, 10",
    "1000000000, 100, 90000, 1000000000",
  })
  void costRises(final int first, final double rise, final int earned, final int cost) {
    assertEquals(cost, new PointCurve(first, rise).cost(earned));
  }

  @DisplayName("A curve that could never pay or would fall is refused")
  @ParameterizedTest
  @CsvSource({"0, 1", "-5, 1", "1000000001, 1", "10, -1", "10, NaN", "10, Infinity"})
  void badCurvesAreRefused(final int first, final double rise) {
    assertThrows(IllegalArgumentException.class, () -> new PointCurve(first, rise));
  }

  @Test
  @DisplayName("A rise that is not a whole number counts")
  void fractionalRise() {
    assertEquals(1025, new PointCurve(1000, 2.5).cost(1));
  }
}
