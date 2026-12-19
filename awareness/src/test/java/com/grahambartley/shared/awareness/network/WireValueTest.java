package com.grahambartley.shared.awareness.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WireValueTest {

  @ParameterizedTest
  @CsvSource({
    "-3.0, 0",
    "0.0, 0",
    "NaN, 0",
    "0.0001, 1",
    "0.99, 1",
    "1.0, 1",
    "1.99, 1",
    "49.999, 49",
    "50.0, 50",
    "99.99, 99",
    "100.0, 100",
    "250.0, 100"
  })
  void roundsDownButKeepsAnyNoticeAtOne(final double value, final int sent) {
    assertEquals(sent, WireValue.of(value));
  }
}
