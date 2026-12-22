package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GunInputTest {

  @ParameterizedTest(name = "gun {0}, held {1}, waiting {2}, ready {3}: holds {4}")
  @CsvSource({
    "true, true, false, true, true",
    "true, false, true, false, true",
    "true, false, true, true, false",
    "true, false, false, false, false",
    "false, true, true, false, false"
  })
  @DisplayName(
      "sprint is held back only while the trigger is held or a waiting shot has not gone yet")
  void holdsSprint(
      final boolean controls,
      final boolean pulled,
      final boolean waiting,
      final boolean ready,
      final boolean holds) {
    assertEquals(holds, GunInput.holdsSprint(controls, pulled, waiting, ready));
  }
}
