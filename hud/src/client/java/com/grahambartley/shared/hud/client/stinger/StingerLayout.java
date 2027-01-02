package com.grahambartley.shared.hud.client.stinger;

record StingerLayout(int screenWidth, int screenHeight, int bossBars, int ribbonWidth) {

  static final int PICTURE_MIDDLE = 33;
  static final int RIBBON_TOP = 56;
  static final int RIBBON_HEIGHT = 22;
  static final int TEXT_TOP = RIBBON_TOP + 7;
  static final int ITEM_SIZE = 32;

  private static final int HEIGHT = RIBBON_TOP + RIBBON_HEIGHT;
  private static final int RIBBON_ENDS = 18;
  private static final int THIRDS = 3;
  private static final int FIRST_BAR_BOTTOM = 17;
  private static final int BAR_SPACING = 19;
  private static final int PICTURE_HALF = 32;
  private static final int ITEM_GAP = 4;

  float scale() {
    final float fitsHeight = Math.min(1.0F, (third() - top()) / HEIGHT);
    return ribbonWidth * fitsHeight > screenWidth ? screenWidth / (float) ribbonWidth : fitsHeight;
  }

  float top() {
    return bossBars == 0
        ? 0.0F
        : Math.min(FIRST_BAR_BOTTOM + (bossBars - 1) * BAR_SPACING, third() / 2.0F);
  }

  int middle() {
    return Math.round(screenWidth / scale() / 2.0F);
  }

  static int ribbonWidth(final int textWidth, final double open) {
    return 2 * RIBBON_ENDS + (int) Math.round(textWidth * open);
  }

  int itemMiddle(final int index) {
    return middle() + PICTURE_HALF + ITEM_GAP + ITEM_SIZE / 2 + index * (ITEM_SIZE + ITEM_GAP);
  }

  boolean fitsItem(final int index) {
    return itemMiddle(index) + ITEM_SIZE / 2 <= 2 * middle();
  }

  private float third() {
    return screenHeight / (float) THIRDS;
  }
}
