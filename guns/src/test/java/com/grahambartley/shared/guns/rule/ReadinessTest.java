package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReadinessTest {

  @ParameterizedTest(name = "drawn at {1}, now {0}, draw {2}: {3}")
  @CsvSource({"100, 100, 6, false", "105, 100, 6, false", "106, 100, 6, true", "100, 100, 0, true"})
  @DisplayName("a gun fires only once its draw time has passed since it came to hand")
  void drawn(final long now, final long drawnAt, final int drawTicks, final boolean drawn) {
    assertEquals(drawn, Readiness.drawn(now, drawnAt, drawTicks));
  }

  @ParameterizedTest(name = "sprinting {0}, now {1}, ended {2}, delay {3}: {4}")
  @CsvSource({
    "true, 200, 0, 3, false",
    "true, 200, 0, 0, false",
    "false, 100, 100, 3, false",
    "false, 102, 100, 3, false",
    "false, 103, 100, 3, true",
    "false, 100, 100, 0, true"
  })
  @DisplayName("no firing while sprinting, and only after the sprint to fire time once it ends")
  void sprintReady(
      final boolean sprinting,
      final long now,
      final long endedAt,
      final int sprintToFire,
      final boolean ready) {
    assertEquals(ready, Readiness.sprintReady(sprinting, now, endedAt, sprintToFire));
  }

  @ParameterizedTest(name = "sprinting {0}, now {1}, ended {2}, delay {3}: {4}")
  @CsvSource({
    "true, 200, 0, 4, 1.0",
    "false, 100, 100, 4, 1.0",
    "false, 101, 100, 4, 0.75",
    "false, 103, 100, 4, 0.25",
    "false, 104, 100, 4, 0.0",
    "false, 150, 100, 4, 0.0",
    "false, 100, 100, 0, 0.0",
    "false, 100, -4611686018427387904, 4, 0.0"
  })
  @DisplayName(
      "the share of the sprint to fire time still to run falls to nothing as the gun is ready")
  void sprintRecovery(
      final boolean sprinting,
      final long now,
      final long endedAt,
      final int sprintToFire,
      final float recovery) {
    assertEquals(
        recovery, Readiness.sprintRecovery(sprinting, now, endedAt, sprintToFire), 1.0E-6F);
  }

  @ParameterizedTest(name = "pulled {0}, sprint started {1}: {2}")
  @CsvSource({"100, 99, false", "100, 100, false", "100, 101, true"})
  @DisplayName("a waiting pull is dropped by a sprint that started after it")
  void sprintedSince(final long pulledAt, final long startedAt, final boolean since) {
    assertEquals(since, Readiness.sprintedSince(pulledAt, startedAt));
  }
}
