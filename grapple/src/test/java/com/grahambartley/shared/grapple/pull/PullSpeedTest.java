package com.grahambartley.shared.grapple.pull;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PullSpeedTest {

  private static final double TOLERANCE = 1.0e-6;

  @ParameterizedTest
  @CsvSource({"0, 0.15", "1, 0.30", "4, 0.75", "9, 1.50", "20, 1.50", "200, 1.50", "-3, 0.15"})
  @DisplayName("a pull builds up to its top speed and holds there")
  void buildsUp(final int pulledTicks, final double expected) {
    assertEquals(expected, PullSpeed.at(pulledTicks, 1.5, 0.15), TOLERANCE);
  }

  @ParameterizedTest
  @ValueSource(doubles = {0.0, -0.5})
  @DisplayName("a pull with no speed or no acceleration never moves")
  void neverMoves(final double nothing) {
    assertEquals(0.0, PullSpeed.at(10, 1.5, nothing), TOLERANCE);
    assertEquals(0.0, PullSpeed.at(10, nothing, 0.15), TOLERANCE);
  }

  @ParameterizedTest
  @CsvSource({
    "38.25, 1.5, 1.5, 46",
    "38.25, 1.5, 0.15, 50",
    "0.0, 1.5, 0.15, 20",
    "100.0, 0.0, 0.15, 20",
    "100.0, 1.5, -1.0, 20",
    "100000.0, 1.5, 0.15, 1220"
  })
  @DisplayName("a pull gets the ticks its distance needs, and a second more")
  void ticksAllowed(
      final double distance, final double top, final double acceleration, final int expected) {
    assertEquals(expected, PullSpeed.ticksAllowed(distance, top, acceleration));
  }
}
