package com.grahambartley.shared.guns.client;

import net.minecraft.util.math.MathHelper;

record CounterPlace(int edge, int width, boolean right) {

  static final int HOTBAR_HALF = 91;
  static final int GAP = 6;
  static final int INDICATOR = 24;
  static final int OFF_HAND_SLOT = 29;
  static final int MARGIN = 2;

  static boolean onRight(final boolean rightHanded, final boolean mainHand) {
    return rightHanded == mainHand;
  }

  static CounterPlace of(
      final int screenWidth,
      final boolean right,
      final boolean mainHand,
      final boolean hotbarIndicator) {
    final int taken = mainHand ? hotbarIndicator ? INDICATOR : 0 : OFF_HAND_SLOT;
    final int out = HOTBAR_HALF + GAP + taken;
    final int centre = screenWidth / 2;
    final int edge = right ? centre + out : centre - out;
    return new CounterPlace(edge, (right ? screenWidth - edge : edge) - MARGIN, right);
  }

  int at(final int offset, final int drawn) {
    return right ? offset : -offset - drawn;
  }

  float scale(final int wanted) {
    return fit(wanted, width);
  }

  int height() {
    return MathHelper.ceil(CounterPanel.HEIGHT * scale(CounterPanel.WIDTH));
  }

  static float fit(final int textWidth, final float space) {
    return textWidth <= space ? 1.0F : Math.max(0.0F, space) / textWidth;
  }
}
