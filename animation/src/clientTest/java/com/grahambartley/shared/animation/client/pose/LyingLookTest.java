package com.grahambartley.shared.animation.client.pose;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LyingLookTest {

  @ParameterizedTest(name = "{0} of the way down, in water {1}, pitch {2}")
  @CsvSource({
    "0.0, false, 30, 0",
    "0.5, false, 30, -45",
    "1.0, false, 30, -90",
    "1.0, true, 30, -120",
    "1.0, true, -30, -60"
  })
  @DisplayName("a body lies flat on land and tilts with the look in water, as vanilla draws it")
  void lean(final float share, final boolean inWater, final float pitch, final double degrees) {
    assertEquals(Math.toRadians(degrees), LyingLook.of(share, inWater, pitch).lean(), 1e-5);
  }

  @ParameterizedTest(name = "{0} of the way down")
  @CsvSource({"0.0, -45", "0.1, 35", "0.5, 35", "1.0, 35"})
  @DisplayName(
      "the look comes from the player as soon as they go down, since the head then drifts from it")
  void pitch(final float share, final double degrees) {
    final float head = (float) Math.toRadians(-45.0);
    assertEquals(Math.toRadians(degrees), LyingLook.of(share, false, 35.0F).lookPitch(head), 1e-5);
  }
}
