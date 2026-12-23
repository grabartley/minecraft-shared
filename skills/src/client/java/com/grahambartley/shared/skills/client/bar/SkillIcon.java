package com.grahambartley.shared.skills.client.bar;

import com.grahambartley.shared.skills.client.api.PowerBarLook;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public final class SkillIcon {

  private static final String TEXTURE = ".png";

  private SkillIcon() {}

  public static void draw(
      final DrawContext context, final Identifier icon, final int x, final int y) {
    final int size = PowerBarLook.ICON_SIZE;
    if (icon.getPath().endsWith(TEXTURE)) {
      context.drawTexture(icon, x, y, 0.0F, 0.0F, size, size, size, size);
    } else {
      context.drawGuiTexture(icon, x, y, size, size);
    }
  }
}
