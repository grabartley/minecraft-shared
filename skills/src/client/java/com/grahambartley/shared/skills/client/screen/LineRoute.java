package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.client.api.SkillStroke;
import java.util.ArrayList;
import java.util.List;

record LineRoute(int fromX, int fromY, int jointX, int toX, int toY) {

  record Piece(int x, int y, int width, int height, boolean down) {}

  static LineRoute between(
      final SkillSpot from, final SkillSpot to, final SkillLayout layout, final int reach) {
    return new LineRoute(
        from.x() + from.size() - reach,
        from.middle(),
        layout.jointX(to.skill().skill().column()),
        to.x() + reach,
        to.middle());
  }

  List<Piece> pieces(final SkillStroke stroke) {
    final int half = stroke.width() / 2;
    final List<Piece> pieces = new ArrayList<>();
    if (fromY == toY) {
      across(pieces, stroke, fromX, toX, fromY - half, 0);
      return pieces;
    }
    across(pieces, stroke, fromX, jointX - half, fromY - half, 0);
    final int first = jointX - half - fromX;
    final int length = Math.abs(toY - fromY) + stroke.width();
    final int top = Math.min(fromY, toY) - half;
    for (final int[] dash : dashes(stroke, first, length)) {
      final int y = toY > fromY ? top + dash[0] : top + length - dash[0] - dash[1];
      pieces.add(new Piece(jointX - half, y, stroke.width(), dash[1], true));
    }
    across(pieces, stroke, jointX - half + stroke.width(), toX, toY - half, first + length);
    return pieces;
  }

  private static void across(
      final List<Piece> pieces,
      final SkillStroke stroke,
      final int from,
      final int to,
      final int y,
      final int walked) {
    for (final int[] dash : dashes(stroke, walked, to - from)) {
      pieces.add(new Piece(from + dash[0], y, dash[1], stroke.width(), false));
    }
  }

  private static List<int[]> dashes(final SkillStroke stroke, final int walked, final int length) {
    if (!stroke.isDashed()) {
      return List.of(new int[] {0, length});
    }
    final int step = stroke.dash() + stroke.gap();
    final List<int[]> dashes = new ArrayList<>();
    for (int start = -(walked % step); start < length; start += step) {
      final int from = Math.max(0, start);
      final int to = Math.min(length, start + stroke.dash());
      if (to > from) {
        dashes.add(new int[] {from, to - from});
      }
    }
    return dashes;
  }
}
