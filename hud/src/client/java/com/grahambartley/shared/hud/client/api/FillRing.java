package com.grahambartley.shared.hud.client.api;

import com.grahambartley.shared.hud.client.ring.RingPixels;
import net.minecraft.client.gui.DrawContext;

public record FillRing(int radius, int thickness, int fillColour, int trackColour, int edgeColour) {

  public static final FillRing CROSSHAIR = new FillRing(21, 2, 0xFFFFFFFF, 0x80404040, 0xA0101010);

  private static final int CROSSHAIR_SIZE = 15;

  public FillRing {
    if (thickness < 1 || radius < thickness) {
      throw new IllegalArgumentException(
          "A ring of radius " + radius + " cannot be " + thickness + " thick");
    }
  }

  public FillRing withFill(final int colour) {
    return new FillRing(radius, thickness, colour, trackColour, edgeColour);
  }

  public void drawRoundCrosshair(final DrawContext context, final float progress) {
    draw(
        context,
        crosshairMiddle(context.getScaledWindowWidth()),
        crosshairMiddle(context.getScaledWindowHeight()),
        progress);
  }

  public void draw(final DrawContext context, final int x, final int y, final float progress) {
    context.draw(
        () ->
            RingPixels.runs(radius, thickness, progress).forEach(run -> fill(context, x, y, run)));
  }

  private void fill(final DrawContext context, final int x, final int y, final RingPixels.Run run) {
    context.fill(
        x + run.fromX(), y + run.y(), x + run.toX(), y + run.y() + 1, colourOf(run.part()));
  }

  private int colourOf(final RingPixels.Part part) {
    return switch (part) {
      case FILL -> fillColour;
      case TRACK -> trackColour;
      case EDGE -> edgeColour;
      case NONE -> 0;
    };
  }

  private static int crosshairMiddle(final int windowSize) {
    return (windowSize - CROSSHAIR_SIZE) / 2 + CROSSHAIR_SIZE / 2;
  }
}
