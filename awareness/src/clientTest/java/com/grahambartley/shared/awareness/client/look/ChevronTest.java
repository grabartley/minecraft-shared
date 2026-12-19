package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ChevronTest {

  @ParameterizedTest
  @CsvSource({
    "0.0, NONE",
    "4.0, NONE",
    "-4.0, NONE",
    "4.01, UP",
    "30.0, UP",
    "-4.01, DOWN",
    "-30.0, DOWN"
  })
  void pointsOnlyWhenMoreThanFourBlocksAboveOrBelow(final double dy, final Chevron chevron) {
    assertEquals(chevron, Chevron.of(dy));
  }
}
