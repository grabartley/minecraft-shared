package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.Guns;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;

final class KeyCap {

  static final int HEIGHT = 11;
  static final int MOUSE_WIDTH = 9;
  static final int PADDING = 3;
  static final int LIP = 2;
  static final int FACE = 0xFFEBEEF2;
  static final int EDGE = 0xFF8B929C;
  static final int LETTER = 0xFF14181E;

  private static final List<Identifier> MOUSE =
      List.of(
          Guns.id("counter/mouse_left"),
          Guns.id("counter/mouse_right"),
          Guns.id("counter/mouse_middle"));

  private KeyCap() {}

  static int width(final TextRenderer text, final KeyBinding key) {
    return mouse(key).isPresent()
        ? MOUSE_WIDTH
        : text.getWidth(key.getBoundKeyLocalizedText()) - 1 + 2 * PADDING;
  }

  static void draw(
      final DrawContext context,
      final TextRenderer text,
      final KeyBinding key,
      final int x,
      final int y) {
    final int width = width(text, key);
    final Optional<Identifier> mouse = mouse(key);
    if (mouse.isPresent()) {
      RenderSystem.enableBlend();
      context.drawGuiTexture(mouse.get(), x, y, width, HEIGHT);
      RenderSystem.disableBlend();
      return;
    }
    rounded(context, x, y + LIP, width, HEIGHT - LIP, EDGE);
    rounded(context, x, y, width, HEIGHT - LIP, FACE);
    context.drawText(text, key.getBoundKeyLocalizedText(), x + PADDING, y + 1, LETTER, false);
  }

  private static void rounded(
      final DrawContext context,
      final int x,
      final int y,
      final int width,
      final int height,
      final int colour) {
    context.fill(x + 1, y, x + width - 1, y + height, colour);
    context.fill(x, y + 1, x + 1, y + height - 1, colour);
    context.fill(x + width - 1, y + 1, x + width, y + height - 1, colour);
  }

  private static Optional<Identifier> mouse(final KeyBinding key) {
    return IntStream.range(0, MOUSE.size())
        .filter(key::matchesMouse)
        .mapToObj(MOUSE::get)
        .findFirst();
  }
}
