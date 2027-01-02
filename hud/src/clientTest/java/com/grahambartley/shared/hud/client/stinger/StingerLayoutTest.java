package com.grahambartley.shared.hud.client.stinger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StingerLayoutTest {

  private static final int SHORT_RIBBON = 100;
  private static final int BOTTOM_OF_THE_RIBBON = 78;

  @ParameterizedTest
  @CsvSource({
    "1920, 1080, 0",
    "960, 540, 2",
    "640, 360, 1",
    "480, 270, 1",
    "427, 240, 0",
    "427, 240, 1",
    "427, 240, 4",
    "320, 120, 0",
    "320, 120, 1"
  })
  void staysInTheTopThirdAndInTheMiddleOfAnyScreen(
      final int width, final int height, final int bars) {
    final StingerLayout layout = new StingerLayout(width, height, bars, SHORT_RIBBON);
    assertTrue(layout.scale() > 0.0F);
    assertTrue(layout.top() + BOTTOM_OF_THE_RIBBON * layout.scale() <= height / 3.0F + 1.0e-3);
    assertEquals(width / 2.0, layout.middle() * layout.scale(), 1.0);
  }

  @ParameterizedTest
  @CsvSource({"427, 240", "1920, 1080"})
  void aScreen240HighOrMoreDrawsThePictureAtItsOwnSize(final int width, final int height) {
    assertEquals(1.0F, new StingerLayout(width, height, 0, SHORT_RIBBON).scale());
  }

  @ParameterizedTest
  @CsvSource({"320, 240, 0, 400", "427, 240, 2, 900", "320, 120, 0, 321"})
  void aRibbonWiderThanTheScreenShrinksToFitIt(
      final int width, final int height, final int bars, final int ribbon) {
    final StingerLayout layout = new StingerLayout(width, height, bars, ribbon);
    assertTrue(ribbon * layout.scale() <= width + 1.0e-3);
    assertTrue(layout.top() + BOTTOM_OF_THE_RIBBON * layout.scale() <= height / 3.0F + 1.0e-3);
  }

  @ParameterizedTest
  @CsvSource({"540, 0, 0", "540, 1, 17", "540, 2, 36", "540, 3, 55", "540, 9, 90", "240, 2, 36"})
  void hangsBelowTheBossBarsButNeverByMoreThanHalfOfItsThird(
      final int height, final int bars, final float top) {
    assertEquals(top, new StingerLayout(960, height, bars, SHORT_RIBBON).top());
  }

  @ParameterizedTest
  @CsvSource({"0.0, 36", "0.5, 76", "1.0, 116"})
  void theRibbonOpensFromItsTwoEndsToTheWidthOfTheText(final double open, final int width) {
    assertEquals(width, StingerLayout.ribbonWidth(80, open));
  }

  @Test
  void itemsLineUpToTheRightOfThePictureAndNeverLeaveTheScreen() {
    final StingerLayout layout = new StingerLayout(320, 240, 0, SHORT_RIBBON);
    assertEquals(160 + 32 + 4 + 16, layout.itemMiddle(0));
    assertEquals(36, layout.itemMiddle(1) - layout.itemMiddle(0));
    assertTrue(layout.fitsItem(2));
    assertFalse(layout.fitsItem(3));
  }
}
