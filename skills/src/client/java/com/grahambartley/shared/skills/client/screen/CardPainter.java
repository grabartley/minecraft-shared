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
      final CardAnchor anchor) {
    if (lines.isEmpty()) {
      return;
    }
    final int screenWidth = context.getScaledWindowWidth();
    final int wrap = CardBox.wrapWidth(screenWidth);
    final List<OrderedText> title = text.wrapLines(lines.getFirst(), wrap);
    final List<OrderedText> shown =
        Stream.concat(
                title.stream(),
                lines.stream().skip(1).flatMap(line -> text.wrapLines(line, wrap).stream()))
            .toList();
    final CardBox box =
        CardBox.beside(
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
          text, shown.get(line), CardBox.PAD, box.lineY(line), theme.textColour());
    }
    context.getMatrices().pop();
  }
}
