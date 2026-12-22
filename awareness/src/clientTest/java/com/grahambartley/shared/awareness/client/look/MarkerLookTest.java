package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MarkerLookTest {

  @ParameterizedTest
  @CsvSource({"0, 0", "1, 1", "11, 1", "12, 2", "50, 5", "56, 6", "89, 9", "99, 9", "100, 9"})
  void fillsFromTheBottomInWholeRows(final int value, final int rows) {
    assertEquals(rows, MarkerLook.fillRows(value));
  }

  @Test
  void anyNoticeShowsAtLeastOneRowAndTheFillNeverShrinksAsTheValueRises() {
    for (int value = 1; value <= 100; value++) {
      final int rows = MarkerLook.fillRows(value);
      assertTrue(rows >= 1 && rows <= MarkerLook.FILL_ROWS);
      assertTrue(rows >= MarkerLook.fillRows(value - 1));
    }
  }

  @ParameterizedTest
  @CsvSource({"-1.0, 1.0", "0.0, 1.5", "1.0, 1.2109375", "2.0, 1.0625", "4.0, 1.0", "30.0, 1.0"})
  void popsFromOneAndAHalfOverFourTicks(final float ticks, final float scale) {
    assertEquals(scale, MarkerLook.popScale(ticks), 1.0e-5F);
  }

  @ParameterizedTest
  @CsvSource({"1, 2.0", "2, 1.5", "3, 1.6666666", "4, 1.5", "5, 1.6", "6, 1.5"})
  void drawsOneAndAHalfTimesBiggerInWholeScreenPixels(final int guiScale, final float size) {
    final float drawn = MarkerLook.drawScale(guiScale);
    assertEquals(size, drawn, 1.0e-5F);
    assertEquals(Math.round(drawn * guiScale), drawn * guiScale, 1.0e-4F);
  }
}
