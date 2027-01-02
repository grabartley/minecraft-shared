package com.grahambartley.shared.hud.client.api;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public record FilmStrip(Identifier texture, int size, int frames, boolean loops) {

  public static final int FRAMES_PER_SECOND = 10;

  private static final double ROUNDING = 1.0e-6;

  public FilmStrip {
    if (size < 1 || frames < 1) {
      throw new IllegalArgumentException(
          texture + " cannot have " + frames + " frames of size " + size);
    }
  }

  public static FilmStrip once(final Identifier texture, final int size, final int frames) {
    return new FilmStrip(texture, size, frames, false);
  }

  public static FilmStrip looping(final Identifier texture, final int size, final int frames) {
    return new FilmStrip(texture, size, frames, true);
  }

  public void draw(
      final DrawContext context, final int middleX, final int middleY, final double seconds) {
    if (seconds < 0.0) {
      return;
    }
    context.drawTexture(
        texture,
        middleX - size / 2,
        middleY - size / 2,
        0.0F,
        (float) frameAt(seconds) * size,
        size,
        size,
        size,
        size * frames);
  }

  private int frameAt(final double seconds) {
    final int passed = (int) (seconds * FRAMES_PER_SECOND + ROUNDING);
    return loops ? passed % frames : Math.min(passed, frames - 1);
  }
}
