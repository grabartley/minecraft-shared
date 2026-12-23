package com.grahambartley.shared.skills.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;

record TabRow(int y, List<Integer> lefts, List<Integer> widths) {

  static final int HEIGHT = 20;
  static final int GAP = 2;
  static final int PAD = 4;

  TabRow {
    lefts = List.copyOf(lefts);
    widths = List.copyOf(widths);
  }

  static TabRow of(
      final int left, final int panelTop, final int room, final List<Integer> nameWidths) {
    final List<Integer> wanted =
        nameWidths.stream().map(name -> PAD * 3 + PowerBarRow.ICON + name).toList();
    final int gaps = GAP * Math.max(0, wanted.size() - 1);
    final int sum = wanted.stream().mapToInt(Integer::intValue).sum();
    final int most = sum + gaps <= room ? sum : (room - gaps) / wanted.size();
    final List<Integer> lefts = new ArrayList<>();
    final List<Integer> widths = new ArrayList<>();
    int x = left;
    for (final int width : wanted) {
      lefts.add(x);
      widths.add(Math.min(width, most));
      x += Math.min(width, most) + GAP;
    }
    return new TabRow(panelTop - HEIGHT, lefts, widths);
  }

  OptionalInt at(final double mouseX, final double mouseY) {
    if (mouseY < y || mouseY >= y + HEIGHT) {
      return OptionalInt.empty();
    }
    return IntStream.range(0, lefts.size())
        .filter(tab -> mouseX >= lefts.get(tab) && mouseX < lefts.get(tab) + widths.get(tab))
        .findFirst();
  }

  int nameX(final int tab) {
    return lefts.get(tab) + PAD * 2 + PowerBarRow.ICON;
  }

  int nameRoom(final int tab) {
    return Math.max(0, widths.get(tab) - PAD * 3 - PowerBarRow.ICON);
  }
}
