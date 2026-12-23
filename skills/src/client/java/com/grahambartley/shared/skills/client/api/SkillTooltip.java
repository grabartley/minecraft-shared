package com.grahambartley.shared.skills.client.api;

import com.grahambartley.shared.skills.client.screen.CardAnchor;
import com.grahambartley.shared.skills.client.screen.CardPainter;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public final class SkillTooltip {

  private SkillTooltip() {}

  public static void draw(
      final DrawContext context,
      final TextRenderer text,
      final SkillTheme theme,
      final List<Text> lines,
      final int mouseX,
      final int mouseY) {
    CardPainter.draw(context, text, theme, lines, CardAnchor.mouse(mouseX, mouseY));
  }
}
