package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CounterStatusTest {

  @ParameterizedTest(name = "empty {0}, low {1}, key reloads {2}, use reloads {3}: {4}")
  @CsvSource({
    "false, false, true, true, READY",
    "false, true, true, true, LOW",
    "true, true, true, true, PRESS_RELOAD",
    "true, true, true, false, PRESS_RELOAD",
    "true, true, false, true, HOLD_USE",
    "true, true, false, false, EMPTY"
  })
  @DisplayName("an empty gun names the way it can be reloaded, the reload key first")
  void status(
      final boolean empty,
      final boolean low,
      final boolean keyReloads,
      final boolean useReloads,
      final CounterStatus status) {
    assertEquals(status, CounterStatus.of(empty, low, keyReloads, useReloads));
  }
}
