package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ViewConeTest {

  @ParameterizedTest
  @CsvSource({
    "0, 0, true",
    "80, 0, true",
    "-80, 0, true",
    "80.1, 0, false",
    "0, 60, true",
    "0, -60, true",
    "0, 60.1, false",
    "180, 0, false"
  })
  void eyesSeeEightyEitherSideAndSixtyUpOrDown(
      final double yaw, final double pitch, final boolean seen) {
    assertEquals(seen, ViewCone.EYES.contains(yaw, pitch));
  }

  @ParameterizedTest
  @CsvSource({"30, 30, true", "30.1, 0, false", "0, -30.1, false"})
  void aLensSeesThirtyEachWay(final double yaw, final double pitch, final boolean seen) {
    assertEquals(seen, ViewCone.LENS.contains(yaw, pitch));
  }

  @Test
  void refusesAnglesOutsideASphere() {
    assertThrows(IllegalArgumentException.class, () -> new ViewCone(-1.0, 10.0));
    assertThrows(IllegalArgumentException.class, () -> new ViewCone(181.0, 10.0));
    assertThrows(IllegalArgumentException.class, () -> new ViewCone(10.0, 91.0));
    assertThrows(IllegalArgumentException.class, () -> new ViewCone(Double.NaN, 10.0));
  }
}
