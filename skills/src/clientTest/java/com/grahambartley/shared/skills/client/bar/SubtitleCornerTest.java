package com.grahambartley.shared.skills.client.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.client.api.PowerBarSpot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SubtitleCornerTest {

  private static final int WIDTH = 480;
  private static final int HEIGHT = 270;

  @Test
  @DisplayName("subtitles stay put over a row that stands on the bottom of the screen")
  void rowAtTheBottom() {
    assertEquals(untouched(), corner(new PowerBarSpot(337, 248, true), false));
  }

  @Test
  @DisplayName("the lowest subtitle ends 3 pixels above a raised row")
  void raisedRow() {
    assertEquals(new SubtitleCorner(WIDTH, 235), corner(new PowerBarSpot(337, 208, true), false));
  }

  @Test
  @DisplayName("subtitles clear the page sign over a row too")
  void pageSign() {
    assertEquals(new SubtitleCorner(WIDTH, 225), corner(new PowerBarSpot(337, 208, true), true));
  }

  @Test
  @DisplayName("subtitles move to the left of a column that reaches down to them")
  void column() {
    assertEquals(new SubtitleCorner(456, HEIGHT), corner(new PowerBarSpot(456, 136, false), false));
  }

  @Test
  @DisplayName("subtitles stay put when the bar is far from them")
  void farAway() {
    assertEquals(untouched(), corner(new PowerBarSpot(100, 208, true), false));
    assertEquals(untouched(), corner(new PowerBarSpot(456, 40, false), false));
  }

  private static SubtitleCorner untouched() {
    return new SubtitleCorner(WIDTH, HEIGHT);
  }

  private static SubtitleCorner corner(final PowerBarSpot spot, final boolean pageSign) {
    return SubtitleCorner.beside(spot, 5, pageSign, WIDTH, HEIGHT);
  }
}
