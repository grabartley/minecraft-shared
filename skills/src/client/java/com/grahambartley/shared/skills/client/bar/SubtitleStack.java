package com.grahambartley.shared.skills.client.bar;

import com.grahambartley.shared.skills.client.api.PowerBarLook;
import com.grahambartley.shared.skills.client.api.PowerBarSpot;

public record SubtitleStack(int right, int bottom, int width, int lines) {

  static final int GAP = 3;
  static final int LINE_HEIGHT = 10;
  static final int USUAL_WIDTH = 160;
  static final int USUAL_LINES = 5;

  private static final int BOX_EDGE = LINE_HEIGHT / 2;

  public static SubtitleStack drawnAt(
      final float x, final float y, final int line, final int textWidth, final int lines) {
    final int half = textWidth / 2 + 1;
    return new SubtitleStack(
        (int) x + half, (int) y + BOX_EDGE + line * LINE_HEIGHT, 2 * half, lines);
  }

  Move clearOf(final PowerBarSpot spot, final int slots, final boolean pageSign) {
    final int end = spot.x() + (spot.across() ? slots : 1) * PowerBarLook.SLOT_SIZE;
    final int foot = spot.y() + (spot.across() ? 1 : slots) * PowerBarLook.SLOT_SIZE;
    if (end <= right - Math.max(width, USUAL_WIDTH)
        || foot <= bottom - Math.max(lines, USUAL_LINES) * LINE_HEIGHT) {
      return Move.NONE;
    }
    if (!spot.across()) {
      return new Move(Math.max(0, right + 1 - spot.x()), 0);
    }
    final int top = pageSign ? PowerBarPainter.signY(spot) : spot.y();
    return new Move(0, Math.max(0, bottom + GAP - top));
  }

  public record Move(int left, int up) {

    static final Move NONE = new Move(0, 0);
  }
}
