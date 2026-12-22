package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PenetrationTest {

  @ParameterizedTest(name = "{0} blocks passed: {1}")
  @CsvSource({"0, 10", "1, 8", "2, 6.4", "-1, 10"})
  @DisplayName("a shot loses 20% of its damage through each block")
  void damage(final int passed, final double left) {
    assertEquals(left, Penetration.damage(10.0, passed, 0.2), 1.0E-9);
  }

  @ParameterizedTest(name = "loss {0}: {1}")
  @CsvSource({"0, 10", "1, 0", "2, 0", "-1, 10"})
  @DisplayName("the loss is kept between nothing and everything")
  void clampedLoss(final double loss, final double left) {
    assertEquals(left, Penetration.damage(10.0, 1, loss), 1.0E-9);
  }

  @ParameterizedTest(name = "penetrable {0}, passed {1}, most {2}: {3}")
  @CsvSource({
    "true, 0, 2, true",
    "true, 1, 2, true",
    "true, 2, 2, false",
    "false, 0, 2, false",
    "true, 0, 0, false"
  })
  @DisplayName("a shot passes at most 2 penetrable blocks and stops at any other block")
  void passes(final boolean penetrable, final int passed, final int most, final boolean passes) {
    assertEquals(passes, Penetration.passes(penetrable, passed, most));
  }
}
