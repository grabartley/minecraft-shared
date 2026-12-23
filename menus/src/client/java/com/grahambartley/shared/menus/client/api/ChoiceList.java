package com.grahambartley.shared.menus.client.api;

import com.grahambartley.shared.menus.client.list.ListGeometry;
import com.grahambartley.shared.menus.client.list.ListScroll;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntPredicate;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

public final class ChoiceList {

  private static final int ITEM_INSET_Y = 1;

  private final ChoiceListLayout layout;
  private final ChoiceListSprites sprites;
  private final Supplier<List<ItemStack>> choices;
  private final IntSupplier picked;
  private final IntPredicate choose;
  private final ListGeometry geometry;
  private final ListScroll scroll;
  private int left;
  private int top;

  public ChoiceList(
      final ChoiceListLayout layout,
      final ChoiceListSprites sprites,
      final Supplier<List<ItemStack>> choices,
      final IntSupplier picked,
      final IntPredicate choose) {
    this.layout = layout;
    this.sprites = sprites;
    this.choices = choices;
    this.picked = picked;
    this.choose = choose;
    this.geometry = new ListGeometry(layout);
    this.scroll = new ListScroll(geometry);
  }

  public void placeOn(final int panelLeft, final int panelTop) {
    left = panelLeft;
    top = panelTop;
  }

  public void draw(
      final DrawContext context,
      final TextRenderer text,
      final double mouseX,
      final double mouseY) {
    final List<ItemStack> shown = current();
    drawScroller(context, shown.size());
    final int hovered = indexAt(shown, mouseX, mouseY).orElse(-1);
    final int first = geometry.firstRow(shown.size(), scroll.amount()) * layout.columns();
    final int end = Math.min(shown.size(), first + layout.rows() * layout.columns());
    for (int index = first; index < end; index++) {
      final int cell = index - first;
      final int x = left + layout.listX() + cell % layout.columns() * ChoiceListLayout.CELL_WIDTH;
      final int y = top + layout.listY() + cell / layout.columns() * ChoiceListLayout.CELL_HEIGHT;
      context.drawGuiTexture(
          spriteFor(index, hovered),
          x,
          y,
          ChoiceListLayout.CELL_WIDTH,
          ChoiceListLayout.CELL_HEIGHT);
      context.drawItem(shown.get(index), x, y + ITEM_INSET_Y);
      context.drawItemInSlot(text, shown.get(index), x, y + ITEM_INSET_Y);
    }
  }

  public void drawTooltip(
      final DrawContext context, final TextRenderer text, final int mouseX, final int mouseY) {
    final List<ItemStack> shown = current();
    indexAt(shown, mouseX, mouseY)
        .ifPresent(index -> context.drawItemTooltip(text, shown.get(index), mouseX, mouseY));
  }

  public boolean click(final double mouseX, final double mouseY) {
    scroll.release();
    final List<ItemStack> shown = current();
    final OptionalInt index = indexAt(shown, mouseX, mouseY);
    if (index.isPresent()) {
      return choose.test(index.getAsInt());
    }
    return geometry.overScroller(mouseX - left, mouseY - top)
        && scroll.grab(shown.size(), mouseY - top);
  }

  public boolean drag(final double mouseY) {
    return scroll.drag(current().size(), mouseY - top);
  }

  public void release() {
    scroll.release();
  }

  public boolean wheel(final double mouseX, final double mouseY, final double notches) {
    return geometry.overPanel(mouseX - left, mouseY - top)
        && scroll.wheel(current().size(), notches);
  }

  private void drawScroller(final DrawContext context, final int count) {
    context.drawGuiTexture(
        geometry.hiddenRows(count) > 0 ? sprites.scroller() : sprites.scrollerDisabled(),
        left + layout.scrollerX(),
        top + layout.scrollerY() + geometry.scrollerOffset(scroll.amount()),
        ChoiceListLayout.SCROLLER_WIDTH,
        ChoiceListLayout.SCROLLER_HEIGHT);
  }

  private Identifier spriteFor(final int index, final int hovered) {
    if (index == picked.getAsInt()) {
      return sprites.picked();
    }
    return index == hovered ? sprites.hovered() : sprites.idle();
  }

  private OptionalInt indexAt(
      final List<ItemStack> shown, final double mouseX, final double mouseY) {
    return geometry.indexAt(shown.size(), scroll.amount(), mouseX - left, mouseY - top);
  }

  private List<ItemStack> current() {
    final List<ItemStack> now = choices.get();
    scroll.follow(now);
    return now;
  }
}
