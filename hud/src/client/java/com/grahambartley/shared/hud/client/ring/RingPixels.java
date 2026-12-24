package com.grahambartley.shared.hud.client.ring;

import java.util.ArrayList;
import java.util.List;

public final class RingPixels {

  public enum Part {
    NONE,
    EDGE,
    TRACK,
    FILL
  }

  public record Run(int y, int fromX, int toX, Part part) {}

  private static final double HALF_PIXEL = 0.5;
  private static final int EDGE_WIDTH = 1;
  private static final double FULL_TURN = 2.0 * Math.PI;

  private RingPixels() {}

  public static List<Run> runs(final int radius, final int thickness, final float progress) {
    final int reach = radius + EDGE_WIDTH;
    final List<Run> runs = new ArrayList<>();
    for (int y = -reach; y <= reach; y++) {
      Part running = Part.NONE;
      int from = -reach;
      for (int x = -reach; x <= reach + 1; x++) {
        final Part part = part(x, y, radius, thickness, progress);
        if (part != running) {
          if (running != Part.NONE) {
            runs.add(new Run(y, from, x, running));
          }
          running = part;
          from = x;
        }
      }
    }
    return runs;
  }

  private static Part part(
      final int x, final int y, final int radius, final int thickness, final float progress) {
    final double distance = Math.hypot(x, y);
    final double outer = radius + HALF_PIXEL;
    final double inner = outer - thickness;
    if (distance >= outer + EDGE_WIDTH || distance < inner - EDGE_WIDTH) {
      return Part.NONE;
    }
    if (distance >= outer || distance < inner) {
      return Part.EDGE;
    }
    return clockwiseFromTop(x, y) < progress ? Part.FILL : Part.TRACK;
  }

  private static double clockwiseFromTop(final int x, final int y) {
    final double turn = Math.atan2(x, -y) / FULL_TURN;
    return turn < 0.0 ? turn + 1.0 : turn;
  }
}
