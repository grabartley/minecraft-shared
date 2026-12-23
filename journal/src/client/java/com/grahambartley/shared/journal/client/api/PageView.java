package com.grahambartley.shared.journal.client.api;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import vazkii.patchouli.api.IComponentRenderContext;

public record PageView(
    DrawContext graphics,
    TextRenderer font,
    IComponentRenderContext book,
    int mouseX,
    int mouseY,
    float tickDelta) {

  public static final int WIDTH = 116;
  public static final int HEIGHT = 156;
  public static final int GAP = 4;
  private static final int TITLE_HEIGHT = 14;

  public static PageView of(
      final DrawContext graphics,
      final IComponentRenderContext book,
      final int mouseX,
      final int mouseY,
      final float tickDelta) {
    return new PageView(
        graphics, MinecraftClient.getInstance().textRenderer, book, mouseX, mouseY, tickDelta);
  }

  public int title(final Text title) {
    final Text styled = title.copy().setStyle(book.getFont());
    graphics.drawText(
        font, styled, (WIDTH - font.getWidth(styled)) / 2, 0, book.getHeaderColor(), false);
    return TITLE_HEIGHT;
  }

  public int write(final Text text, final int top) {
    return write(text, top, book.getTextColor());
  }

  public int write(final Text text, final int top, final int color) {
    int line = top;
    for (final OrderedText row : font.wrapLines(text.copy().setStyle(book.getFont()), WIDTH)) {
      if (line + font.fontHeight > HEIGHT) {
        return HEIGHT;
      }
      graphics.drawText(font, row, 0, line, color, false);
      line += font.fontHeight;
    }
    return line;
  }
}
