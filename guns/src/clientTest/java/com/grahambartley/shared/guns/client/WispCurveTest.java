package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WispCurveTest {

  @ParameterizedTest(name = "{0} ticks old: {1} blocks wide, {2} opaque")
  @CsvSource({"0, 0.1, 0.4", "5, 0.175, 0.3", "10, 0.25, 0", "12, 0.25, 0"})
  @DisplayName("a wisp widens as it fades, and is gone at 10 ticks")
  void curve(final float age, final float width, final float opacity) {
    assertEquals(width, WispCurve.width(age), 1.0E-6F);
    assertEquals(opacity, WispCurve.opacity(age), 1.0E-6F);
  }

  @Test
  @DisplayName("a wisp is never wider than a quarter of a block or more than 40% opaque")
  void limits() {
    for (float age = 0.0F; age <= 12.0F; age += 0.25F) {
      assertTrue(WispCurve.width(age) <= 0.25F);
      assertTrue(WispCurve.opacity(age) <= 0.4F);
    }
  }
}
