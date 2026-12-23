package com.grahambartley.shared.skills.client.api;

import java.util.Objects;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

@FunctionalInterface
public interface SkillBackdrop {

  void paint(DrawContext context, int screenWidth, int screenHeight);

  static SkillBackdrop tiled(final Identifier texture, final int width, final int height) {
    Objects.requireNonNull(texture, "texture");
    if (width < 1 || height < 1) {
      throw new IllegalArgumentException("A tile must be 1 by 1 or more: " + width + "x" + height);
    }
    return (context, screenWidth, screenHeight) ->
        context.drawTexture(texture, 0, 0, 0.0F, 0.0F, screenWidth, screenHeight, width, height);
  }
}
