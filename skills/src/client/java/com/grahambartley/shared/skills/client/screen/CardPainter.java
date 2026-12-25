package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.client.api.SkillTheme;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.TooltipBackgroundRenderer;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

public final class CardPainter {

  private static final float ABOVE_ALL = 400.0F;
  private static final int VANILLA_PAD = 3;

  private CardPainter() {}

  public static void draw(
      final DrawContext context,
      final TextRenderer text,
      final SkillTheme theme,
      final List<Text> lines,
      final Anchor anchor) {
    if (lines.isEmpty()) {
      return;
    }
    final int screenWidth = context.getScaledWindowWidth();
    final int wrap = Box.wrapWidth(screenWidth);
    final List<OrderedText> title = text.wrapLines(lines.getFirst(), wrap);
    final List<OrderedText> shown =
        Stream.concat(
                title.stream(),
                lines.stream().skip(1).flatMap(line -> text.wrapLines(line, wrap).stream()))
            .toList();
    final Box box =
        Box.beside(
            anchor,
            shown.stream().map(text::getWidth).toList(),
            title.size(),
            screenWidth,
            context.getScaledWindowHeight());
    context.getMatrices().push();
    context.getMatrices().translate(box.x(), box.y(), ABOVE_ALL);
    context.getMatrices().scale(box.scale(), box.scale(), 1.0F);
    theme
        .tooltip()
        .ifPresentOrElse(
            sprite -> context.drawGuiTexture(sprite, 0, 0, box.width(), box.height()),
            () ->
                context.draw(
                    () ->
                        TooltipBackgroundRenderer.render(
                            context,
                            VANILLA_PAD + 1,
                            VANILLA_PAD + 1,
                            box.width() - (VANILLA_PAD + 1) * 2,
                            box.height() - (VANILLA_PAD + 1) * 2,
                            0)));
    for (int line = 0; line < shown.size(); line++) {
      context.drawTextWithShadow(
          text, shown.get(line), Box.PAD, box.lineY(line), theme.textColour());
    }
    context.getMatrices().pop();
  }

  public record Anchor(int left, int right, int top) {

    private static final int ABOVE_CURSOR = 12;

    public static Anchor mouse(final int x, final int y) {
      return new Anchor(x, x, y - ABOVE_CURSOR);
    }
  }

  record Box(int x, int y, int width, int height, int titleLines, float scale) {

    static final int PAD = 6;
    static final int LINE = 10;
    static final int TITLE_GAP = 2;
    static final int SIDE_GAP = 12;
    static final int EDGE = 2;
    static final int MOST_WRAP = 200;

    static int wrapWidth(final int screenWidth) {
      return Math.min(MOST_WRAP, screenWidth - (EDGE + PAD) * 2);
    }

    static Box beside(
        final Anchor anchor,
        final List<Integer> lineWidths,
        final int titleLines,
        final int screenWidth,
        final int screenHeight) {
      final int lines = lineWidths.size();
      final int widest = lineWidths.stream().mapToInt(Integer::intValue).max().orElse(0);
      final int width = widest + PAD * 2;
      final int height = LINE * lines - 1 + (titleLines < lines ? TITLE_GAP : 0) + PAD * 2;
      final int roomWidth = screenWidth - EDGE * 2;
      final int roomHeight = screenHeight - EDGE * 2;
      final float scale =
          Math.min(1.0F, Math.min((float) roomWidth / width, (float) roomHeight / height));
      final int shownWidth = Math.min(roomWidth, (int) Math.ceil(width * scale));
      final int shownHeight = Math.min(roomHeight, (int) Math.ceil(height * scale));
      final int rightSide = anchor.right() + SIDE_GAP;
      final int x =
          rightSide + shownWidth <= screenWidth - EDGE
              ? rightSide
              : anchor.left() - SIDE_GAP - shownWidth;
      return new Box(
          Math.clamp(x, EDGE, screenWidth - EDGE - shownWidth),
          Math.clamp(anchor.top(), EDGE, screenHeight - EDGE - shownHeight),
          width,
          height,
          titleLines,
          scale);
    }

    int lineY(final int line) {
      return PAD + line * LINE + (line >= titleLines ? TITLE_GAP : 0);
    }
  }
}
