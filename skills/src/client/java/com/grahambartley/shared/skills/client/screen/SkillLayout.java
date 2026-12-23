package com.grahambartley.shared.skills.client.screen;

import java.util.ArrayList;
import java.util.List;

record SkillLayout(
    int left,
    int top,
    int width,
    int height,
    int contentLeft,
    int contentWidth,
    int contentHeight,
    int viewHeight,
    List<Integer> bandTops,
    int frame,
    double zoom) {

  record Needs(
      List<Integer> lanes,
      int columns,
      int frame,
      int headerWidth,
      int bannerWidth,
      boolean tabs,
      boolean bar,
      int footer) {

    Needs {
      lanes = List.copyOf(lanes);
    }
  }

  static final int COLUMN_GAP = 16;
  static final int LANE_GAP = 6;
  static final int BAND_GAP = 10;
  static final int VIEW_INSET = 4;
  static final int BANNER = 13;
  static final int BANNER_GAP = 4;
  static final int POINTS_TOP = 20;
  static final int HEADER_GAP = 6;
  static final int BAR_GAP = 6;
  static final int PAD = 8;
  static final int BORDER = 6;
  static final int REVEAL = 8;
  static final int MARGIN = 4;
  static final double EDGE_SHARE = 0.08;
  static final int MIN_WIDTH = 200;
  static final int SCROLLER = 6;
  static final int SCROLLER_GAP = 6;
  static final int MIN_THUMB = 16;
  static final int SHOWN_LANES = 3;
  static final int HEADER = POINTS_TOP + PointsRow.HEIGHT + HEADER_GAP;
  static final double ROUNDING = 1.0E-6;

  SkillLayout {
    bandTops = List.copyOf(bandTops);
  }

  static SkillLayout of(final int screenWidth, final int screenHeight, final Needs needs) {
    final int laneStep = needs.frame() + LANE_GAP;
    final List<Integer> bandTops = new ArrayList<>();
    int contentHeight = VIEW_INSET;
    for (final int lanes : needs.lanes()) {
      if (!bandTops.isEmpty()) {
        contentHeight += BAND_GAP;
      }
      bandTops.add(contentHeight);
      contentHeight += bandHeight(lanes, laneStep);
    }
    contentHeight += VIEW_INSET;
    final int contentWidth =
        Math.max(needs.bannerWidth(), needs.columns() * (needs.frame() + COLUMN_GAP) - COLUMN_GAP);
    final int shortestView = Math.min(contentHeight, bandHeight(SHOWN_LANES, laneStep));
    final int above = needs.tabs() ? TabRow.HEIGHT : 0;
    final int foot = needs.bar() ? BAR_GAP + PowerBarRow.SLOT + PAD : PAD;
    final int around = above + HEADER + foot + needs.footer();
    final int leastWidth = panelWidth(contentWidth, true, needs.headerWidth()) + MARGIN * 2;
    final int leastHeight = around + shortestView + MARGIN * 2;
    final double zoom =
        Math.min(
            1.0, Math.min((double) screenWidth / leastWidth, (double) screenHeight / leastHeight));
    final int roomWidth = (int) Math.floor(screenWidth / zoom + ROUNDING);
    final int roomHeight = (int) Math.floor(screenHeight / zoom + ROUNDING);
    final int edge = Math.max(MARGIN, (int) Math.round(roomHeight * EDGE_SHARE));
    final int viewHeight =
        Math.max(shortestView, Math.min(contentHeight, roomHeight - edge * 2 - around));
    final boolean scrolls = contentHeight > viewHeight;
    final int width = panelWidth(contentWidth, scrolls, needs.headerWidth());
    final int left = (roomWidth - width) / 2;
    return new SkillLayout(
        left,
        above + (roomHeight - around - viewHeight) / 2,
        width,
        HEADER + viewHeight + foot,
        left + (width - innerWidth(contentWidth, scrolls)) / 2,
        contentWidth,
        contentHeight,
        viewHeight,
        bandTops,
        needs.frame(),
        zoom);
  }

  private static int bandHeight(final int lanes, final int laneStep) {
    return BANNER + BANNER_GAP + lanes * laneStep - LANE_GAP;
  }

  private static int innerWidth(final int contentWidth, final boolean scrolls) {
    return contentWidth + (scrolls ? SCROLLER_GAP + SCROLLER : 0);
  }

  private static int panelWidth(
      final int contentWidth, final boolean scrolls, final int headerWidth) {
    return Math.max(
        Math.max(MIN_WIDTH, headerWidth + PAD * 2), innerWidth(contentWidth, scrolls) + PAD * 2);
  }

  double unzoom(final double screen) {
    return screen / zoom;
  }

  int screen(final double layout) {
    return (int) Math.round(layout * zoom);
  }

  int right() {
    return left + width;
  }

  int bottom() {
    return top + height;
  }

  int centre() {
    return left + width / 2;
  }

  int laneStep() {
    return frame + LANE_GAP;
  }

  int viewTop() {
    return top + HEADER;
  }

  int viewBottom() {
    return viewTop() + viewHeight;
  }

  boolean inView(final double y) {
    return y >= viewTop() && y < viewBottom();
  }

  int nodeX(final int column) {
    return contentLeft + column * (frame + COLUMN_GAP);
  }

  int nodeY(final int band, final int lane, final int scroll) {
    return bannerY(band, scroll) + BANNER + BANNER_GAP + lane * laneStep();
  }

  int jointX(final int column) {
    return nodeX(column) - COLUMN_GAP / 2;
  }

  int bannerY(final int band, final int scroll) {
    return viewTop() + bandTops.get(band) - scroll;
  }

  boolean scrolls() {
    return maxScroll() > 0;
  }

  int maxScroll() {
    return contentHeight - viewHeight;
  }

  int scrollerX() {
    return contentLeft + contentWidth + SCROLLER_GAP;
  }

  int thumbHeight() {
    return Math.max(MIN_THUMB, viewHeight * viewHeight / contentHeight);
  }

  int thumbY(final int scroll) {
    return viewTop() + (scrolls() ? (int) Math.round((double) travel() * scroll / maxScroll()) : 0);
  }

  double scrollForThumb(final double thumbTop) {
    return (thumbTop - viewTop()) * maxScroll() / travel();
  }

  boolean overScroller(final double x, final double y) {
    return scrolls() && x >= scrollerX() && x < scrollerX() + SCROLLER && inView(y);
  }

  boolean overThumb(final double x, final double y, final int scroll) {
    return overScroller(x, y) && y >= thumbY(scroll) && y < thumbY(scroll) + thumbHeight();
  }

  int pointsY() {
    return top + POINTS_TOP;
  }

  int powerBarY() {
    return bottom() - PAD - PowerBarRow.SLOT;
  }

  private int travel() {
    return viewHeight - thumbHeight();
  }
}
