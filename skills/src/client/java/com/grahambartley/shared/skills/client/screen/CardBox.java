package com.grahambartley.shared.skills.client.screen;

import java.util.List;

record CardBox(int x, int y, int width, int height, int titleLines, float scale) {

  static final int PAD = 6;
  static final int LINE = 10;
  static final int TITLE_GAP = 2;
  static final int SIDE_GAP = 12;
  static final int EDGE = 2;
  static final int MOST_WRAP = 200;

  static int wrapWidth(final int screenWidth) {
    return Math.min(MOST_WRAP, screenWidth - (EDGE + PAD) * 2);
  }

  static CardBox beside(
      final CardAnchor anchor,
      final List<Integer> lineWidths,
      final int titleLines,
      final int screenWidth,
      final int screenHeight) {
    final int lines = lineWidths.size();
    final int widest = lineWidths.stream().mapToInt(Integer::intValue).max().orElse(0);
    final int width = widest + PAD * 2;
    final int height = LINE * lines - 1 + (titleLines < lines ? TITLE_GAP : 0) + PAD * 2;
    final int roomWidth = screenWidth - EDGE * 2;
    final int roomHeight = screenHeight - EDGE * 2;
    final float scale =
        Math.min(1.0F, Math.min((float) roomWidth / width, (float) roomHeight / height));
    final int shownWidth = Math.min(roomWidth, (int) Math.ceil(width * scale));
    final int shownHeight = Math.min(roomHeight, (int) Math.ceil(height * scale));
    final int rightSide = anchor.right() + SIDE_GAP;
    final int x =
        rightSide + shownWidth <= screenWidth - EDGE
            ? rightSide
            : anchor.left() - SIDE_GAP - shownWidth;
    return new CardBox(
        Math.clamp(x, EDGE, screenWidth - EDGE - shownWidth),
        Math.clamp(anchor.top(), EDGE, screenHeight - EDGE - shownHeight),
        width,
        height,
        titleLines,
        scale);
  }

  int lineY(final int line) {
    return PAD + line * LINE + (line >= titleLines ? TITLE_GAP : 0);
  }
}
