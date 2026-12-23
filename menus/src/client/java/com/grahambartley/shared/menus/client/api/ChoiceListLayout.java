package com.grahambartley.shared.menus.client.api;

public record ChoiceListLayout(
    int listX, int listY, int columns, int rows, int scrollerX, int scrollerY) {

  public static final int CELL_WIDTH = 16;
  public static final int CELL_HEIGHT = 18;
  public static final int SCROLLER_WIDTH = 12;
  public static final int SCROLLER_HEIGHT = 15;

  public ChoiceListLayout {
    if (columns < 1 || rows < 1) {
      throw new IllegalArgumentException(
          "A choice list needs at least 1 column and 1 row but has " + columns + " by " + rows);
    }
  }

  public int listWidth() {
    return columns * CELL_WIDTH;
  }

  public int listHeight() {
    return rows * CELL_HEIGHT;
  }
}
