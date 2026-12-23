package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class SkillLayoutTest {

  private static final int FOOTER = 17;
  private static final int LEAST_SCALED_WIDTH = 320;
  private static final int LEAST_SCALED_HEIGHT = 240;

  record Screen(int windowWidth, int windowHeight, int guiScale, int width, int height) {

    static Screen of(final int windowWidth, final int windowHeight, final int guiScale) {
      int scale = 1;
      while (scale < guiScale
          && windowWidth / (scale + 1) >= LEAST_SCALED_WIDTH
          && windowHeight / (scale + 1) >= LEAST_SCALED_HEIGHT) {
        scale++;
      }
      return new Screen(
          windowWidth,
          windowHeight,
          guiScale,
          Math.ceilDiv(windowWidth, scale),
          Math.ceilDiv(windowHeight, scale));
    }
  }

  static Stream<Screen> screens() {
    return Stream.of(
            new int[] {854, 480},
            new int[] {1280, 720},
            new int[] {1366, 768},
            new int[] {1920, 1080},
            new int[] {2560, 1440},
            new int[] {3840, 2160})
        .flatMap(
            window ->
                IntStream.rangeClosed(1, 6)
                    .mapToObj(scale -> Screen.of(window[0], window[1], scale)));
  }

  @ParameterizedTest
  @MethodSource("screens")
  @DisplayName("An ordinary tree fits every window at every GUI scale without zooming out")
  void ordinaryTreeKeepsItsSize(final Screen screen) {
    final SkillLayout layout = of(screen, 4, 3, 3, 2);
    assertEquals(1.0, layout.zoom());
    assertFits(layout, screen.width(), screen.height());
  }

  @ParameterizedTest
  @MethodSource("screens")
  @DisplayName("The widest tree the data allows still fits, zoomed out only as far as it must be")
  void widestTreeFits(final Screen screen) {
    final SkillLayout layout = of(screen, 32, 32);
    assertFits(layout, screen.width(), screen.height());
    if (layout.zoom() < 1.0) {
      final double shown = (layout.width() + 2 * SkillLayout.MARGIN) * layout.zoom();
      assertTrue(shown > screen.width() - 2, () -> "Zoomed out too far: " + shown);
    }
  }

  @Test
  @DisplayName("A screen too low for the fixed parts and three lanes zooms out to show them")
  void lowScreen() {
    final SkillLayout layout = SkillLayout.of(400, 120, needs(3, 5));
    assertTrue(layout.zoom() < 1.0);
    assertFits(layout, 400, 120);
    assertTrue(layout.viewHeight() >= 3 * layout.laneStep());
  }

  @Test
  @DisplayName("The tree scrolls only when it is taller than its view")
  void scrolls() {
    final SkillLayout small = SkillLayout.of(640, 360, needs(3, 2));
    assertFalse(small.scrolls());
    assertEquals(small.contentHeight(), small.viewHeight());
    final SkillLayout tall = SkillLayout.of(640, 360, needs(3, 5, 5, 5));
    assertTrue(tall.scrolls());
    assertEquals(tall.contentHeight(), tall.viewHeight() + tall.maxScroll());
  }

  @Test
  @DisplayName("Bands follow one another and each skill sits at its column and row inside its band")
  void places() {
    final SkillLayout layout = SkillLayout.of(854, 480, needs(3, 2, 1));
    assertEquals(layout.nodeX(0) + layout.frame() + SkillLayout.COLUMN_GAP, layout.nodeX(1));
    assertEquals(layout.nodeY(0, 0, 0) + layout.laneStep(), layout.nodeY(0, 1, 0));
    assertTrue(layout.nodeY(0, 0, 0) > layout.bannerY(0, 0));
    assertTrue(layout.bannerY(1, 0) > layout.nodeY(0, 1, 0) + layout.frame());
    assertEquals(layout.nodeY(1, 0, 0) - 30, layout.nodeY(1, 0, 30));
    assertTrue(layout.nodeX(2) + layout.frame() <= layout.right() - SkillLayout.BORDER);
  }

  @Test
  @DisplayName("A line's bend lies in the gap before a column and touches no skill")
  void joints() {
    final SkillLayout layout = SkillLayout.of(854, 480, needs(3, 2));
    assertTrue(layout.jointX(2) > layout.nodeX(1) + layout.frame());
    assertTrue(layout.jointX(2) < layout.nodeX(2));
  }

  @Test
  @DisplayName("Points and the power bar keep their place outside the scrolling view")
  void fixedParts() {
    final SkillLayout layout = SkillLayout.of(427, 240, needs(3, 5, 5));
    assertTrue(layout.pointsY() + PointsRow.HEIGHT < layout.viewTop());
    assertTrue(layout.powerBarY() > layout.viewBottom());
    assertTrue(layout.powerBarY() + PowerBarRow.SLOT < layout.bottom());
  }

  @Test
  @DisplayName("The scroller's thumb travels its whole track and dragging it scrolls to match")
  void thumb() {
    final SkillLayout layout = SkillLayout.of(427, 240, needs(3, 5, 5));
    assertEquals(layout.viewTop(), layout.thumbY(0));
    assertEquals(layout.viewBottom(), layout.thumbY(layout.maxScroll()) + layout.thumbHeight());
    assertEquals(0.0, layout.scrollForThumb(layout.viewTop()));
    assertEquals(
        layout.maxScroll(),
        layout.scrollForThumb(layout.viewBottom() - layout.thumbHeight()),
        0.01);
    final int x = layout.scrollerX();
    assertTrue(layout.overThumb(x, layout.viewTop(), 0));
    assertTrue(layout.overScroller(x, layout.viewBottom() - 1));
    assertFalse(layout.overThumb(x, layout.viewBottom() - 1, 0));
    assertFalse(layout.overScroller(x - 1, layout.viewTop()));
    assertFalse(layout.overScroller(x, layout.viewBottom()));
  }

  @Test
  @DisplayName("A tree that fits has no scroller to point at")
  void noScroller() {
    final SkillLayout layout = SkillLayout.of(854, 480, needs(3, 1));
    assertFalse(layout.overScroller(layout.scrollerX(), layout.viewTop()));
    assertEquals(layout.viewTop(), layout.thumbY(0));
  }

  @Test
  @DisplayName("A spot on the screen and its place in the zoomed layout turn into each other")
  void zoomBothWays() {
    final SkillLayout layout = SkillLayout.of(320, 240, needs(32, 3));
    assertTrue(layout.zoom() < 1.0);
    assertEquals(160, layout.screen(layout.unzoom(160)));
  }

  @Test
  @DisplayName("A tree with no skills still gives a panel")
  void empty() {
    final SkillLayout layout = SkillLayout.of(427, 240, needs(1));
    assertEquals(List.of(), layout.bandTops());
    assertFalse(layout.scrolls());
  }

  private static SkillLayout of(final Screen screen, final int columns, final Integer... lanes) {
    return SkillLayout.of(screen.width(), screen.height(), needs(columns, lanes));
  }

  private static SkillLayout.Needs needs(final int columns, final Integer... lanes) {
    return new SkillLayout.Needs(List.of(lanes), columns, 26, 180, 100, true, true, FOOTER);
  }

  private static void assertFits(final SkillLayout layout, final int width, final int height) {
    assertAll(
        () -> assertTrue(layout.screen(layout.left()) >= 0),
        () -> assertTrue(layout.screen(layout.right()) <= width),
        () -> assertTrue(layout.screen(layout.top() - TabRow.HEIGHT) >= 0),
        () -> assertTrue(layout.screen(layout.bottom() + FOOTER) <= height));
  }
}
