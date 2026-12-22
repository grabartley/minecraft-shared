package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BlendTest {

  @ParameterizedTest(name = "from {0} to {1} at {2} is {3}")
  @CsvSource({
    "3, 1, 0, 3",
    "3, 1, 1, 1",
    "3, 1, 0.5, 2",
    "1, 1.25, 0.5, 1.125",
    "3, 1, -1, 3",
    "3, 1, 2, 1"
  })
  void between(final double from, final double to, final double share, final double expected) {
    assertEquals(expected, Blend.between(from, to, share), 1.0E-9);
  }
}
