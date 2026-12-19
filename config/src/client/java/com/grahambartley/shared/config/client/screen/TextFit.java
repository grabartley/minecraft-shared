package com.grahambartley.shared.config.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

public final class TextFit {

  public static final String ELLIPSIS = "...";

  private TextFit() {}

  public static List<String> wrap(
      final String text, final int width, final ToIntFunction<String> measure) {
    final List<String> lines = new ArrayList<>();
    final String trimmed = text.strip();
    if (trimmed.isEmpty()) {
      return lines;
    }
    String line = "";
    for (final String word : trimmed.split("\\s+")) {
      final String joined = line.isEmpty() ? word : line + " " + word;
      if (measure.applyAsInt(joined) <= width) {
        line = joined;
        continue;
      }
      if (!line.isEmpty()) {
        lines.add(line);
      }
      line = word;
      while (measure.applyAsInt(line) > width && line.length() > 1) {
        final int cut = longestPrefix(line, width, measure);
        lines.add(line.substring(0, cut));
        line = line.substring(cut);
      }
    }
    lines.add(line);
    return lines;
  }

  public static List<String> fit(
      final String text, final int width, final int maxLines, final ToIntFunction<String> measure) {
    final List<String> lines = wrap(text, width, measure);
    if (lines.size() <= maxLines) {
      return lines;
    }
    final List<String> kept = new ArrayList<>(lines.subList(0, maxLines));
    final String last = kept.get(maxLines - 1);
    final int room = width - measure.applyAsInt(ELLIPSIS);
    final String cut = last.substring(0, longestPrefix(last, room, measure)).stripTrailing();
    kept.set(maxLines - 1, cut + ELLIPSIS);
    return kept;
  }

  private static int longestPrefix(
      final String text, final int width, final ToIntFunction<String> measure) {
    int length = 0;
    while (length < text.length() && measure.applyAsInt(text.substring(0, length + 1)) <= width) {
      length++;
    }
    return Math.max(1, Math.min(length, text.length()));
  }
}
