package com.grahambartley.shared.config.client.screen;

public final class ConfigLayout {

  public static final int HEADER_HEIGHT = 33;
  public static final int SEARCH_HEADER_HEIGHT = 48;
  public static final int SEARCH_GAP = 4;
  public static final int MAX_SEARCH_WIDTH = 200;
  public static final int BUTTON_BAR_HEIGHT = 33;
  public static final int MESSAGE_HEIGHT = 12;
  public static final int MAX_MESSAGE_LINES = 2;
  public static final int LINE_HEIGHT = 10;
  public static final int ROW_PADDING = 3;
  public static final int MIN_ROW_HEIGHT = 26;
  public static final int CONTROL_WIDTH = 100;
  public static final int CONTROL_HEIGHT = 20;
  public static final int GAP = 8;
  public static final int SIDE_MARGIN = 10;
  public static final int SCROLLBAR_MARGIN = 10;
  public static final int SCROLLBAR_WIDTH = 6;
  public static final int SCROLLBAR_SPACE = SCROLLBAR_MARGIN + SCROLLBAR_WIDTH;
  public static final int MAX_ROW_WIDTH = 360;
  public static final int HEADING_ABOVE = 10;
  public static final int HEADING_BELOW = 4;
  public static final int NOTE_HEIGHT = LINE_HEIGHT + 4;
  public static final int MAX_DESCRIPTION_LINES = 2;
  public static final int MAX_TOOLTIP_WIDTH = 200;
  public static final int MAX_BUTTON_WIDTH = 98;
  public static final int BUTTON_GAP = 4;
  public static final int BUTTON_COUNT = 3;

  private ConfigLayout() {}

  public static int rowWidth(final int screenWidth) {
    return Math.min(MAX_ROW_WIDTH, screenWidth - 2 * (SIDE_MARGIN + SCROLLBAR_SPACE));
  }

  public static int searchWidth(final int screenWidth) {
    return Math.min(MAX_SEARCH_WIDTH, rowWidth(screenWidth));
  }

  public static int messageWidth(final int screenWidth) {
    return screenWidth - 2 * SIDE_MARGIN;
  }

  public static int messageY(final int slotY, final int buttonsY, final int messageHeight) {
    return Math.min(slotY, buttonsY - messageHeight);
  }

  public static int labelWidth(final int rowWidth) {
    return rowWidth - CONTROL_WIDTH - GAP;
  }

  public static int controlX(final int rowLeft, final int rowWidth) {
    return rowLeft + rowWidth - CONTROL_WIDTH;
  }

  public static int controlY(final int rowTop, final int rowHeight) {
    return rowTop + (rowHeight - CONTROL_HEIGHT) / 2;
  }

  public static int settingHeight(
      final int labelLines, final int hintLines, final int descriptionLines) {
    final int lines = labelLines + hintLines + Math.min(descriptionLines, MAX_DESCRIPTION_LINES);
    return Math.max(MIN_ROW_HEIGHT, 2 * ROW_PADDING + lines * LINE_HEIGHT);
  }

  public static int headingHeight() {
    return HEADING_ABOVE + 2 * LINE_HEIGHT + HEADING_BELOW;
  }

  public static int footerHeight() {
    return BUTTON_BAR_HEIGHT + MESSAGE_HEIGHT;
  }

  public static int bodyHeight(final int screenHeight) {
    return screenHeight - HEADER_HEIGHT - footerHeight();
  }

  public static int tooltipWidth(final int screenWidth) {
    return Math.min(MAX_TOOLTIP_WIDTH, screenWidth / 2);
  }

  public static int buttonWidth(final int screenWidth) {
    final int room = screenWidth - 2 * SIDE_MARGIN - (BUTTON_COUNT - 1) * BUTTON_GAP;
    return Math.min(MAX_BUTTON_WIDTH, room / BUTTON_COUNT);
  }
}
