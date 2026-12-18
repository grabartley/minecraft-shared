package com.grahambartley.shared.structures.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShortestFloatTest {

  @ParameterizedTest
  @CsvSource({
    "0.12, 0.12",
    "0.1, 0.1",
    "1.0, 1.0",
    "2.5, 2.5",
    "100.0, 100.0",
    "-0.25, -0.25",
    "0.0001, 0.0001",
    "0.00001, 1e-05",
    "1e16, 1e+16",
    "123456789012345.0, 123456789012345.0",
    "1.5e-07, 1.5e-07"
  })
  void matchesPythonRepr(final double value, final String python) {
    assertEquals(python, ShortestFloat.repr(value));
  }

  @ParameterizedTest
  @CsvSource({"0.0, 0.0", "-0.0, -0.0"})
  void keepsTheSignOfZero(final double value, final String python) {
    assertEquals(python, ShortestFloat.repr(value));
  }
}
