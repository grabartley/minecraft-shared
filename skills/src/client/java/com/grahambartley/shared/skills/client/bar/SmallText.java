package com.grahambartley.shared.skills.client.bar;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public final class SmallText {

  private static final float SCALE = 0.5F;

  private SmallText() {}

  public static void draw(
      final DrawContext context,
      final TextRenderer text,
      final String shown,
      final int x,
      final int y,
      final int colour) {
    context.getMatrices().push();
    context.getMatrices().translate(x, y, 0.0F);
    context.getMatrices().scale(SCALE, SCALE, 1.0F);
    context.drawTextWithShadow(text, shown, 0, 0, colour);
    context.getMatrices().pop();
  }

  static int width(final TextRenderer text, final String shown) {
    return Math.round(text.getWidth(shown) * SCALE);
  }
}
