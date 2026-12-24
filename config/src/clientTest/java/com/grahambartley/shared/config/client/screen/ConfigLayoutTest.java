package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ConfigLayoutTest {

  private static final int VANILLA_SCROLLBAR_MARGIN = 10;
  private static final int VANILLA_SCROLLBAR_WIDTH = 6;
  private static final int TALLEST_ROW =
      ConfigLayout.settingHeight(1, 1, ConfigLayout.MAX_DESCRIPTION_LINES);

  static Stream<Arguments> screens() {
    return IntStream.rangeClosed(240, 1080)
        .filter(height -> height % 20 == 0)
        .boxed()
        .flatMap(
            height ->
                Stream.of(height * 4 / 3, height * 16 / 9)
                    .flatMap(
                        width ->
                            IntStream.rangeClosed(1, 4)
                                .mapToObj(scale -> Arguments.of(width, height, scale))));
  }

  private static int vanillaScale(final int width, final int height, final int chosen) {
    int scale = 1;
    while (scale != chosen
        && scale < width
        && scale < height
        && width / (scale + 1) >= 320
        && height / (scale + 1) >= 240) {
      scale++;
    }
    return scale;
  }

  private static int scaled(final int pixels, final int scale) {
    return (int) Math.ceil((double) pixels / scale);
  }

  @ParameterizedTest(name = "{0}x{1} at GUI scale {2}")
  @MethodSource("screens")
  @DisplayName("every part fits from 240 to 1080 pixels high at GUI scale 1 to 4")
  void fits(final int windowWidth, final int windowHeight, final int chosenScale) {
    final int scale = vanillaScale(windowWidth, windowHeight, chosenScale);
    final int width = scaled(windowWidth, scale);
    final int height = scaled(windowHeight, scale);
    final int row = ConfigLayout.rowWidth(width);
    final int rowLeft = width / 2 - row / 2;
    final int scrollbarRight = rowLeft + row + VANILLA_SCROLLBAR_MARGIN + VANILLA_SCROLLBAR_WIDTH;
    assertTrue(rowLeft >= ConfigLayout.SIDE_MARGIN, "row inside the left margin");
    assertTrue(
        scrollbarRight <= width - ConfigLayout.SIDE_MARGIN, "scrollbar inside the right margin");
    assertTrue(ConfigLayout.labelWidth(row) >= 150, "labels keep room beside the control");
    assertTrue(
        ConfigLayout.controlX(rowLeft, row) + ConfigLayout.CONTROL_WIDTH <= rowLeft + row,
        "control inside the row");
    final int buttons =
        ConfigLayout.BUTTON_COUNT * ConfigLayout.buttonWidth(width)
            + (ConfigLayout.BUTTON_COUNT - 1) * ConfigLayout.BUTTON_GAP;
    assertTrue(buttons <= width - 2 * ConfigLayout.SIDE_MARGIN, "footer buttons fit");
    assertTrue(ConfigLayout.buttonWidth(width) >= 90, "footer buttons keep their words");
    assertTrue(
        ConfigLayout.bodyHeight(height) >= ConfigLayout.headingHeight() + 2 * TALLEST_ROW,
        "a heading and two full rows show at once");
    assertTrue(ConfigLayout.tooltipWidth(width) <= ConfigLayout.MAX_TOOLTIP_WIDTH);
    assertTrue(ConfigLayout.tooltipWidth(width) <= width / 2);
  }

  @Test
  @DisplayName("vanilla's scale rule caps the scale on small windows")
  void scaleRule() {
    assertEquals(1, vanillaScale(320, 240, 4));
    assertEquals(4, vanillaScale(1920, 1080, 4));
    assertEquals(4, vanillaScale(1440, 1080, 0));
    assertEquals(3, vanillaScale(1200, 900, 0));
  }

  @Test
  @DisplayName("rows are at least 26 high and descriptions stop at two lines")
  void rowHeights() {
    assertEquals(26, ConfigLayout.settingHeight(1, 1, 0));
    assertEquals(46, ConfigLayout.settingHeight(1, 1, 2));
    assertEquals(46, ConfigLayout.settingHeight(1, 1, 9));
    assertEquals(56, ConfigLayout.settingHeight(2, 1, 2));
  }

  @Test
  @DisplayName("headings have more space above than below and the control is centred")
  void spacing() {
    assertTrue(ConfigLayout.HEADING_ABOVE > ConfigLayout.HEADING_BELOW);
    assertEquals(103, ConfigLayout.controlY(100, 26));
    assertEquals(360, ConfigLayout.rowWidth(1000));
    assertEquals(200, ConfigLayout.tooltipWidth(1000));
    assertEquals(150, ConfigLayout.tooltipWidth(300));
  }

  @Test
  @DisplayName(
      "a one line message keeps its place and a two line one fits between the list and the buttons")
  void messageY() {
    final int fontHeight = 9;
    final int buttonHeight = 20;
    final int contentHeight = ConfigLayout.MESSAGE_HEIGHT + buttonHeight;
    final int slot = (ConfigLayout.footerHeight() - contentHeight) / 2;
    final int buttons = slot + ConfigLayout.MESSAGE_HEIGHT;
    assertEquals(slot, ConfigLayout.messageY(slot, buttons, fontHeight));
    final int tallest = ConfigLayout.MAX_MESSAGE_LINES * fontHeight;
    final int top = ConfigLayout.messageY(slot, buttons, tallest);
    assertTrue(top >= 0, "below the list");
    assertTrue(top + tallest <= buttons, "above the buttons");
  }
}
