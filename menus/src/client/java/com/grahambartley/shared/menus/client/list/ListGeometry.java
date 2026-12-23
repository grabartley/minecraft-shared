package com.grahambartley.shared.menus.client.list;

import com.grahambartley.shared.menus.client.api.ChoiceListLayout;
import java.util.OptionalInt;
import net.minecraft.util.math.MathHelper;

public record ListGeometry(ChoiceListLayout layout) {

  public int hiddenRows(final int count) {
    return Math.max(0, MathHelper.ceilDiv(count, layout.columns()) - layout.rows());
  }

  public int firstRow(final int count, final double amount) {
    return (int) Math.round(amount * hiddenRows(count));
  }

  public OptionalInt indexAt(final int count, final double amount, final double x, final double y) {
    final double across = x - layout.listX();
    final double down = y - layout.listY();
    if (!within(across, layout.listWidth()) || !within(down, layout.listHeight())) {
      return OptionalInt.empty();
    }
    final int row = firstRow(count, amount) + (int) (down / ChoiceListLayout.CELL_HEIGHT);
    final int index = row * layout.columns() + (int) (across / ChoiceListLayout.CELL_WIDTH);
    return index < count ? OptionalInt.of(index) : OptionalInt.empty();
  }

  public boolean overScroller(final double x, final double y) {
    return within(x - layout.scrollerX(), ChoiceListLayout.SCROLLER_WIDTH)
        && within(y - layout.scrollerY(), layout.listHeight());
  }

  public boolean overPanel(final double x, final double y) {
    final int left = Math.min(layout.listX(), layout.scrollerX());
    final int right =
        Math.max(
            layout.listX() + layout.listWidth(),
            layout.scrollerX() + ChoiceListLayout.SCROLLER_WIDTH);
    final int top = Math.min(layout.listY(), layout.scrollerY());
    final int bottom = Math.max(layout.listY(), layout.scrollerY()) + layout.listHeight();
    return within(x - left, right - left) && within(y - top, bottom - top);
  }

  public double amountForDrag(final double y) {
    final double along = y - layout.scrollerY() - ChoiceListLayout.SCROLLER_HEIGHT / 2.0;
    return MathHelper.clamp(along / travel(), 0.0, 1.0);
  }

  public int scrollerOffset(final double amount) {
    return (int) (amount * travel());
  }

  private int travel() {
    return layout.listHeight() - ChoiceListLayout.SCROLLER_HEIGHT;
  }

  private static boolean within(final double offset, final int length) {
    return offset >= 0 && offset < length;
  }
}
