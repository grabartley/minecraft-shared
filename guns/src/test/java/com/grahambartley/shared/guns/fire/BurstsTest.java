package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BurstsTest {

  @ParameterizedTest
  @CsvSource({
    "100, 100, 2, false",
    "101, 100, 2, false",
    "102, 100, 2, true",
    "103, 100, 2, true",
    "101, 100, 1, true",
    "104, 100, 5, false"
  })
  @DisplayName("the next shot of a burst is due a whole gap after the last one")
  void due(final long now, final long lastShot, final int gap, final boolean due) {
    assertEquals(due, Bursts.due(now, lastShot, gap));
  }
}
