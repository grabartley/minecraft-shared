package com.grahambartley.shared.guns.control;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BashesTest {

  @ParameterizedTest(name = "now {0}, last {1}: {2}")
  @CsvSource({"100, 100, false", "119, 100, false", "120, 100, true", "100, -1000, true"})
  @DisplayName("a bash comes once every 20 ticks")
  void ready(final long now, final long last, final boolean ready) {
    assertEquals(ready, Bashes.ready(now, last));
  }
}
