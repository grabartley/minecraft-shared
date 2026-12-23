package com.grahambartley.shared.journal.client.page;

import net.minecraft.client.gui.screen.Screen;
import vazkii.patchouli.client.book.gui.GuiBook;

record PageMouse(double x, double y) {

  static PageMouse of(final Screen book, final double givenX, final double givenY) {
    final GuiBook open = (GuiBook) book;
    return new PageMouse(open.getRelativeX(givenX), open.getRelativeY(givenY));
  }

  boolean within(final int width, final int height) {
    return x >= 0 && x < width && y >= 0 && y < height;
  }
}
