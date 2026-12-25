package com.grahambartley.shared.testmod.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MarkerTooltipTest {

  @ParameterizedTest(name = "{0} reads as {1}")
  @CsvSource({"1, One marker", "16, 16 markers"})
  void aStackReadsAsItsCount(int count, String line) {
    assertEquals(line, MarkerTooltip.line(count));
  }
}
