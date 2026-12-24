package com.grahambartley.shared.menus.client.recipe;

import net.minecraft.client.gui.ScreenRect;

record PanelPlace(int left, int top, int stationLeft, boolean covers) {

  static final int WIDTH = 147;
  static final int HEIGHT = 166;
  static final int TABS_WIDTH = 30;
  static final int CHOSEN_TAB_SHIFT = 2;
  static final int BUTTON_WIDTH = 20;
  static final int BUTTON_GAP = 2;

  private static final int VANILLA_STATION_WIDTH = 176;
  private static final int NARROW_WINDOW = 379;
  private static final int WIDE_SHIFT = 86;
  private static final int WIDE_STATION_LEFT = 177;
  private static final int WIDE_MARGIN = 200;

  static PanelPlace of(
      final int windowWidth, final int windowHeight, final int stationWidth, final boolean open) {
    final int centred = (windowWidth - WIDTH) / 2;
    final int top = (windowHeight - HEIGHT) / 2;
    final int wider = stationWidth - VANILLA_STATION_WIDTH;
    final boolean narrow = windowWidth < NARROW_WINDOW + wider;
    if (narrow || !open) {
      return new PanelPlace(centred, top, (windowWidth - stationWidth) / 2, narrow && open);
    }
    final int shift = Math.floorDiv(wider, 2);
    return new PanelPlace(
        centred - WIDE_SHIFT - shift,
        top,
        WIDE_STATION_LEFT + (windowWidth - VANILLA_STATION_WIDTH - WIDE_MARGIN) / 2 - shift,
        false);
  }

  ScreenRect bounds() {
    final int tabs = TABS_WIDTH + CHOSEN_TAB_SHIFT;
    final int button = covers ? BUTTON_GAP + BUTTON_WIDTH : 0;
    return new ScreenRect(left - tabs, top, tabs + WIDTH + button, HEIGHT);
  }
}
