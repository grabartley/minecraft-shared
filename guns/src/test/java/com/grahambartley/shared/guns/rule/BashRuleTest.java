package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BashRuleTest {

  @Test
  @DisplayName("a bash deals 3 from a one-handed gun and 4 from a two-handed one")
  void damage() {
    assertEquals(3.0F, BashRule.damage(false));
    assertEquals(4.0F, BashRule.damage(true));
  }

  @ParameterizedTest(name = "now {0}, last {1}: {2}")
  @CsvSource({"100, 100, false", "119, 100, false", "120, 100, true", "100, -1000, true"})
  @DisplayName("a bash comes once every 20 ticks")
  void ready(final long now, final long last, final boolean ready) {
    assertEquals(ready, BashRule.ready(now, last));
  }
}
