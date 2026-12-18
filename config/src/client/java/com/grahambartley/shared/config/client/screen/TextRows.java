package com.grahambartley.shared.config.client.screen;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Selectable;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

public final class TextRows {

  public static final int WHITE = 0xFFFFFFFF;
  public static final int GREY = 0xFFA0A0A0;
  public static final int RED = 0xFFFF5555;

  private TextRows() {}

  public static List<OrderedText> tooltip(
      final TextRenderer font, final List<Text> paragraphs, final int width) {
    return paragraphs.stream()
        .flatMap(paragraph -> TextFit.wrap(paragraph.getString(), width, font::getWidth).stream())
        .map(line -> Text.literal(line).asOrderedText())
        .toList();
  }

  public static final class Heading extends ConfigListWidget.Row {

    private final TextRenderer font;
    private final Text title;
    private final String description;
    private final List<String> shown;
    private final Consumer<List<OrderedText>> tooltip;
    private final int tooltipWidth;

    public Heading(
        final TextRenderer font,
        final Text title,
        final Text description,
        final int width,
        final int tooltipWidth,
        final Consumer<List<OrderedText>> tooltip) {
      this.font = font;
      this.title = title;
      this.description = description.getString();
      this.shown = TextFit.fit(this.description, width, 1, font::getWidth);
      this.tooltip = tooltip;
      this.tooltipWidth = tooltipWidth;
    }

    @Override
    public int height() {
      return ConfigLayout.headingHeight();
    }

    @Override
    public void render(
        final DrawContext context,
        final int index,
        final int y,
        final int x,
        final int width,
        final int height,
        final int mouseX,
        final int mouseY,
        final boolean hovered,
        final float delta) {
      final int top = y + ConfigLayout.HEADING_ABOVE;
      context.drawTextWithShadow(
          font, title.copy().styled(style -> style.withBold(true)), x, top, WHITE);
      if (!shown.isEmpty()) {
        context.drawTextWithShadow(font, shown.getFirst(), x, top + ConfigLayout.LINE_HEIGHT, GREY);
      }
      if (hovered && !shown.isEmpty() && !shown.getFirst().equals(description)) {
        tooltip.accept(tooltip(font, List.of(Text.literal(description)), tooltipWidth));
      }
    }

    @Override
    public List<? extends net.minecraft.client.gui.Element> children() {
      return List.of();
    }

    @Override
    public List<? extends Selectable> selectableChildren() {
      return List.of();
    }
  }

  public static final class Note extends ConfigListWidget.Row {

    private final TextRenderer font;
    private final String text;

    public Note(final TextRenderer font, final Text text, final int width) {
      this.font = font;
      this.text = TextFit.fit(text.getString(), width, 1, font::getWidth).getFirst();
    }

    @Override
    public int height() {
      return ConfigLayout.NOTE_HEIGHT;
    }

    @Override
    public void render(
        final DrawContext context,
        final int index,
        final int y,
        final int x,
        final int width,
        final int height,
        final int mouseX,
        final int mouseY,
        final boolean hovered,
        final float delta) {
      context.drawTextWithShadow(font, text, x, y + 2, GREY);
    }

    @Override
    public List<? extends net.minecraft.client.gui.Element> children() {
      return List.of();
    }

    @Override
    public List<? extends Selectable> selectableChildren() {
      return List.of();
    }
  }
}
