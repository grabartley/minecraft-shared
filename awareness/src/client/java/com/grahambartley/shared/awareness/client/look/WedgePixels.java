package com.grahambartley.shared.awareness.client.look;

import java.util.ArrayList;
import java.util.List;

public final class WedgePixels {

  public static final float OUTLINE_WIDTH = 1.0F;

  public enum Cell {
    OUTSIDE,
    FILL,
    OUTLINE
  }

  public record Run(int y, int fromX, int toX, Cell cell) {}

  private WedgePixels() {}

  public static List<Run> runs(final Triangle wedge, final boolean outlined) {
    final Triangle inner = outlined ? wedge.inset(OUTLINE_WIDTH) : wedge;
    final int left = (int) Math.floor(min(wedge.tipX(), wedge.leftX(), wedge.rightX()));
    final int right = (int) Math.ceil(max(wedge.tipX(), wedge.leftX(), wedge.rightX()));
    final int top = (int) Math.floor(min(wedge.tipY(), wedge.leftY(), wedge.rightY()));
    final int bottom = (int) Math.ceil(max(wedge.tipY(), wedge.leftY(), wedge.rightY()));
    final List<Run> runs = new ArrayList<>();
    for (int y = top; y < bottom; y++) {
      Cell running = Cell.OUTSIDE;
      int from = left;
      for (int x = left; x <= right; x++) {
        final Cell cell = x < right ? cell(wedge, inner, x, y) : Cell.OUTSIDE;
        if (cell != running) {
          if (running != Cell.OUTSIDE) {
            runs.add(new Run(y, from, x, running));
          }
          running = cell;
          from = x;
        }
      }
    }
    return runs;
  }

  private static Cell cell(final Triangle wedge, final Triangle inner, final int x, final int y) {
    final float centreX = x + 0.5F;
    final float centreY = y + 0.5F;
    if (!wedge.contains(centreX, centreY)) {
      return Cell.OUTSIDE;
    }
    return inner.contains(centreX, centreY) ? Cell.FILL : Cell.OUTLINE;
  }

  private static float min(final float a, final float b, final float c) {
    return Math.min(a, Math.min(b, c));
  }

  private static float max(final float a, final float b, final float c) {
    return Math.max(a, Math.max(b, c));
  }
}
