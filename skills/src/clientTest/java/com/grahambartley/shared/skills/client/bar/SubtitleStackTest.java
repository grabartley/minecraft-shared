package com.grahambartley.shared.skills.client.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.client.api.PowerBarSpot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SubtitleStackTest {

  private static final SubtitleStack SHORT = new SubtitleStack(479, 240, 80, 2);
  private static final PowerBarSpot RAISED_ROW = new PowerBarSpot(337, 208, true);

  @Test
  @DisplayName("the stack is worked out from where the game draws any one of its lines")
  void drawnAt() {
    final SubtitleStack stack = new SubtitleStack(479, 240, 102, 3);
    assertEquals(stack, SubtitleStack.drawnAt(428, 235, 0, 100, 3));
    assertEquals(stack, SubtitleStack.drawnAt(428, 215, 2, 100, 3));
  }

  @Test
  @DisplayName("subtitles stay put over a row that stands on the bottom of the screen")
  void rowAtTheBottom() {
    assertEquals(SubtitleStack.Move.NONE, move(SHORT, new PowerBarSpot(337, 248, true), false));
  }

  @Test
  @DisplayName("the lowest subtitle ends 3 pixels above a raised row")
  void raisedRow() {
    assertEquals(new SubtitleStack.Move(0, 35), move(SHORT, RAISED_ROW, false));
  }

  @Test
  @DisplayName("subtitles clear the page sign over a row too")
  void pageSign() {
    assertEquals(new SubtitleStack.Move(0, 45), move(SHORT, RAISED_ROW, true));
  }

  @Test
  @DisplayName("subtitles that something else has lifted only move the rest of the way")
  void alreadyLifted() {
    assertEquals(
        new SubtitleStack.Move(0, 25), move(new SubtitleStack(479, 230, 80, 2), RAISED_ROW, false));
    assertEquals(
        SubtitleStack.Move.NONE, move(new SubtitleStack(479, 200, 80, 2), RAISED_ROW, false));
  }

  @Test
  @DisplayName("subtitles move to the left of a column that reaches down to them")
  void column() {
    assertEquals(
        new SubtitleStack.Move(24, 0), move(SHORT, new PowerBarSpot(456, 136, false), false));
  }

  @Test
  @DisplayName("subtitles stay put when the bar is far from them")
  void farAway() {
    assertEquals(SubtitleStack.Move.NONE, move(SHORT, new PowerBarSpot(100, 208, true), false));
    assertEquals(SubtitleStack.Move.NONE, move(SHORT, new PowerBarSpot(456, 40, false), false));
  }

  @Test
  @DisplayName("a sixth line moves the subtitles away from a column that five lines stay under")
  void manyLines() {
    final PowerBarSpot column = new PowerBarSpot(456, 80, false);
    assertEquals(SubtitleStack.Move.NONE, move(new SubtitleStack(479, 240, 80, 5), column, false));
    assertEquals(
        new SubtitleStack.Move(24, 0), move(new SubtitleStack(479, 240, 80, 6), column, false));
  }

  @Test
  @DisplayName("a long line moves the subtitles above a row that a short one stays beside")
  void longLine() {
    final PowerBarSpot row = new PowerBarSpot(180, 208, true);
    assertEquals(SubtitleStack.Move.NONE, move(SHORT, row, false));
    assertEquals(
        new SubtitleStack.Move(0, 35), move(new SubtitleStack(479, 240, 220, 2), row, false));
  }

  private static SubtitleStack.Move move(
      final SubtitleStack stack, final PowerBarSpot spot, final boolean pageSign) {
    return stack.clearOf(spot, 5, pageSign);
  }
}
