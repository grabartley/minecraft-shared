package com.grahambartley.shared.journal.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vazkii.patchouli.api.IComponentRenderContext;

class PageViewTest {

  private static final int HEADER = 0x552211;
  private static final int BODY = 0x111111;
  private static final int LINE = 9;

  private final DrawContext graphics = mock(DrawContext.class);
  private final TextRenderer font = mock(TextRenderer.class);
  private final IComponentRenderContext book = mock(IComponentRenderContext.class);
  private final PageView page = new PageView(graphics, font, book, 0, 0, 0.0F);

  @BeforeEach
  void book() {
    when(book.getFont()).thenReturn(Style.EMPTY);
    when(book.getHeaderColor()).thenReturn(HEADER);
    when(book.getTextColor()).thenReturn(BODY);
  }

  private void wrapsTo(final int rows) {
    when(font.wrapLines(any(), eq(PageView.WIDTH)))
        .thenReturn(Collections.nCopies(rows, OrderedText.EMPTY));
  }

  @Test
  @DisplayName("a title sits in the middle of the page in the book's header colour")
  void title() {
    when(font.getWidth(any(Text.class))).thenReturn(40);
    assertEquals(14, page.title(Text.literal("Contracts")));
    verify(graphics).drawText(eq(font), any(Text.class), eq(38), eq(0), eq(HEADER), eq(false));
  }

  @Test
  @DisplayName("wrapped text runs down the page in the book's text colour")
  void write() {
    wrapsTo(2);
    assertEquals(20 + 2 * LINE, page.write(Text.literal("Two rows"), 20));
    verify(graphics).drawText(font, OrderedText.EMPTY, 0, 20, BODY, false);
    verify(graphics).drawText(font, OrderedText.EMPTY, 0, 20 + LINE, BODY, false);
  }

  @Test
  @DisplayName("rows that would run off the bottom are left out and the page reads as full")
  void full() {
    wrapsTo(4);
    assertEquals(
        PageView.HEIGHT, page.write(Text.literal("Long"), PageView.HEIGHT - 2 * LINE, HEADER));
    verify(graphics, times(2))
        .drawText(
            any(TextRenderer.class),
            any(OrderedText.class),
            anyInt(),
            anyInt(),
            eq(HEADER),
            anyBoolean());
  }
}
