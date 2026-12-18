package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PieceScaleTest {

  @ParameterizedTest(name = "({0}, {1}) times {2}")
  @CsvSource({"1, 1, 0.9375", "0.9, 1.1, 2", "1.2, 0.8, 0"})
  @DisplayName("a body's own size scales both of a piece's draw scales alike")
  void times(final float width, final float height, final float by) {
    assertEquals(new PieceScale(width * by, height * by), new PieceScale(width, height).times(by));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({"0.9375", "1.5"})
  @DisplayName("a uniform scale is the same across and up")
  void uniform(final float scale) {
    assertEquals(new PieceScale(scale, scale), PieceScale.uniform(scale));
  }
}
