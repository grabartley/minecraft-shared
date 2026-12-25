package com.grahambartley.shared.config.client.screen;

import java.util.Collection;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.ParentElement;
import net.minecraft.client.gui.widget.ElementListWidget;

public final class ConfigListWidget extends ElementListWidget<ConfigListWidget.Row> {

  private static final int TOP_PADDING = 4;

  private final int rowWidth;

  public ConfigListWidget(
      final MinecraftClient client,
      final int width,
      final int height,
      final int y,
      final int rowWidth) {
    super(client, width, height, y, ConfigLayout.MIN_ROW_HEIGHT);
    this.rowWidth = rowWidth;
  }

  public void add(final Row row) {
    addEntry(row);
  }

  public void show(final Collection<? extends Row> rows) {
    clearEntries();
    rows.forEach(this::addEntry);
  }

  @Override
  public int getRowWidth() {
    return rowWidth;
  }

  @Override
  protected int getRowTop(final int index) {
    int top = getY() + TOP_PADDING - (int) getScrollAmount() + headerHeight;
    for (int before = 0; before < index; before++) {
      top += getEntry(before).height();
    }
    return top;
  }

  @Override
  protected int getRowBottom(final int index) {
    return getRowTop(index) + getEntry(index).height();
  }

  @Override
  protected int getMaxPosition() {
    return children().stream().mapToInt(Row::height).sum() + headerHeight;
  }

  @Override
  protected void renderList(
      final DrawContext context, final int mouseX, final int mouseY, final float delta) {
    final int left = getRowLeft();
    final int width = getRowWidth();
    int top = getRowTop(0);
    for (int index = 0; index < getEntryCount(); index++) {
      final Row row = getEntry(index);
      final int height = row.height();
      row.place(left, top, width);
      if (top + height >= getY() && top <= getBottom()) {
        final boolean hovered = isMouseOver(mouseX, mouseY) && row.contains(mouseX, mouseY);
        row.render(context, index, top, left, width, height, mouseX, mouseY, hovered, delta);
      }
      top += height;
    }
  }

  @Override
  public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
    updateScrollingState(mouseX, mouseY, button);
    if (!isMouseOver(mouseX, mouseY)) {
      return false;
    }
    for (final Row row : children()) {
      if (row.contains(mouseX, mouseY) && row.mouseClicked(mouseX, mouseY, button)) {
        final Element focused = getFocused();
        if (focused != row && focused instanceof ParentElement parent) {
          parent.setFocused(null);
        }
        setFocused(row);
        setDragging(true);
        return true;
      }
    }
    return onScrollbar(mouseX);
  }

  private boolean onScrollbar(final double mouseX) {
    return isScrollbarVisible()
        && mouseX >= getScrollbarX()
        && mouseX < getScrollbarX() + ConfigLayout.SCROLLBAR_WIDTH;
  }

  @Override
  protected void ensureVisible(final Row row) {
    final int index = children().indexOf(row);
    if (index < 0) {
      return;
    }
    final int top = getRowTop(index);
    final int above = top - getY() - TOP_PADDING - headerHeight;
    if (above < 0) {
      setScrollAmount(getScrollAmount() + above);
      return;
    }
    final int below = getBottom() - (top + row.height()) - TOP_PADDING;
    if (below < 0) {
      setScrollAmount(getScrollAmount() - below);
    }
  }

  public abstract static class Row extends ElementListWidget.Entry<Row> {

    private int left;
    private int top;
    private int width;

    public abstract int height();

    void place(final int rowLeft, final int rowTop, final int rowWidth) {
      this.left = rowLeft;
      this.top = rowTop;
      this.width = rowWidth;
    }

    boolean contains(final double mouseX, final double mouseY) {
      return mouseX >= left && mouseX < left + width && mouseY >= top && mouseY < top + height();
    }

    @Override
    public boolean isMouseOver(final double mouseX, final double mouseY) {
      return contains(mouseX, mouseY);
    }
  }
}
