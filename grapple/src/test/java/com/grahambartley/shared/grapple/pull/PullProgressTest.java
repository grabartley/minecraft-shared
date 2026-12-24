package com.grahambartley.shared.grapple.pull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PullProgressTest {

  private static final PullProgress START = PullProgress.startingAt(20.0, 2);

  @ParameterizedTest
  @CsvSource({
    "18.0, 18.0, 0",
    "19.95, 19.95, 0",
    "19.96, 20.0, 1",
    "20.0, 20.0, 1",
    "24.0, 20.0, 1"
  })
  @DisplayName("only getting meaningfully closer clears the idle count")
  void closing(final double distance, final double closest, final int idle) {
    assertEquals(new PullProgress(closest, 2, idle), START.closedTo(distance, 2));
  }

  @Test
  @DisplayName("20 ticks without getting closer stop a pull, and 19 do not")
  void stops() {
    PullProgress progress = START;
    for (int tick = 0; tick < 19; tick++) {
      progress = progress.closedTo(20.0, 2);
    }
    assertFalse(progress.hasStoppedFor(20));
    assertTrue(progress.closedTo(20.0, 2).hasStoppedFor(20));
    assertFalse(progress.closedTo(19.0, 2).hasStoppedFor(20));
  }

  @Test
  @DisplayName("a player who has a longer way round again starts afresh from there")
  void longerWay() {
    assertEquals(new PullProgress(21.0, 3, 0), START.closedTo(21.0, 3));
    assertEquals(new PullProgress(20.0, 2, 1), START.closedTo(21.0, 1));
  }

  @Test
  @DisplayName("neither the distance nor the idle count goes below zero")
  void neverNegative() {
    assertEquals(new PullProgress(0.0, 1, 0), new PullProgress(-1.0, 1, -20));
  }
}
