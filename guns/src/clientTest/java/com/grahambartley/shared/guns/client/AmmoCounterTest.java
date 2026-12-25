package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AmmoCounterTest {

  @ParameterizedTest(
      name = "empty {0}, low {1}, may reload {2}, key reloads {3}, use reloads {4}: {5}")
  @CsvSource({
    "false, false, true, true, true, READY",
    "false, true, true, true, true, LOW",
    "true, true, true, true, true, PRESS_RELOAD",
    "true, true, true, true, false, PRESS_RELOAD",
    "true, true, true, false, true, HOLD_USE",
    "true, true, true, false, false, EMPTY",
    "false, false, false, true, true, READY",
    "false, true, false, true, true, LOW",
    "true, true, false, true, true, EMPTY",
    "true, true, false, false, true, EMPTY"
  })
  @DisplayName(
      "an empty gun names the way it can be reloaded, the reload key first, if it may be reloaded")
  void status(
      final boolean empty,
      final boolean low,
      final boolean mayReload,
      final boolean keyReloads,
      final boolean useReloads,
      final AmmoCounter.Status status) {
    assertEquals(status, AmmoCounter.Status.of(empty, low, mayReload, keyReloads, useReloads));
  }
}
