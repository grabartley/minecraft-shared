package com.grahambartley.shared.skills.client.screen;

record PointsRow(int left, int top, int countWidth, int detailWidth) {

  static final int ICON = 16;
  static final int SIZED_FOR = 999;
  static final int COUNT_SCALE = 2;
  static final int GAP = 4;
  static final int DETAIL_GAP = 10;
  static final int BAR_TOP = 11;
  static final int BAR_HEIGHT = 13;
  static final int BAR_BORDER = 2;
  static final int LEAST_BAR = 90;
  static final int HEIGHT = BAR_TOP + BAR_HEIGHT;
  private static final int DIGIT_HEIGHT = 7;

  static PointsRow centred(
      final int centre, final int top, final int countTextWidth, final int detailTextWidth) {
    final PointsRow row =
        new PointsRow(0, top, countTextWidth * COUNT_SCALE, Math.max(LEAST_BAR, detailTextWidth));
    return new PointsRow(centre - row.width() / 2, top, row.countWidth, row.detailWidth);
  }

  int width() {
    return detailX() + detailWidth - left;
  }

  int countX() {
    return left + ICON + GAP;
  }

  int countTop() {
    return top + (HEIGHT - COUNT_SCALE * DIGIT_HEIGHT) / 2;
  }

  int detailX() {
    return countX() + countWidth + DETAIL_GAP;
  }

  int barTop() {
    return top + BAR_TOP;
  }

  int barTextTop() {
    return barTop() + (BAR_HEIGHT - DIGIT_HEIGHT) / 2;
  }

  int barCentre() {
    return detailX() + detailWidth / 2;
  }

  int filled(final double experience, final int cost) {
    return (int)
        Math.round((detailWidth - BAR_BORDER * 2) * Math.clamp(experience / cost, 0.0, 1.0));
  }

  boolean overCount(final double x, final double y) {
    return x >= left && x < countX() + countWidth && y >= top && y < top + HEIGHT;
  }

  boolean overBar(final double x, final double y) {
    return x >= detailX()
        && x < detailX() + detailWidth
        && y >= barTop()
        && y < barTop() + BAR_HEIGHT;
  }
}
