package com.grahambartley.shared.grapple.pull;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PullerTest {

  @ParameterizedTest
  @CsvSource({"-1, 1", "0, 1", "1, 2", "50, 2", "51, 3", "200, 5"})
  @DisplayName("a player answers a tick later, and later still with their ping")
  void lag(final int latencyMillis, final int ticks) {
    assertEquals(ticks, Puller.lagTicks(latencyMillis));
  }
}
