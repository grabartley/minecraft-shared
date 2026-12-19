package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TextFitTest {

  private static final ToIntFunction<String> CHARS = String::length;

  @Test
  @DisplayName("text wraps at word boundaries within the width")
  void wraps() {
    assertEquals(List.of("one two", "three"), TextFit.wrap("one two three", 7, CHARS));
    assertEquals(List.of(), TextFit.wrap("   ", 7, CHARS));
  }

  @Test
  @DisplayName("a word longer than the width is split")
  void longWord() {
    assertEquals(List.of("abcd", "efgh", "ij"), TextFit.wrap("abcdefghij", 4, CHARS));
  }

  @Test
  @DisplayName("text over the line limit ends its last line in an ellipsis that fits")
  void ellipsis() {
    final List<String> lines = TextFit.fit("one two three four five", 9, 2, CHARS);
    assertEquals(List.of("one two", "three..."), lines);
    lines.forEach(line -> assertEquals(true, line.length() <= 9));
  }

  @Test
  @DisplayName("text within the limit is untouched")
  void untouched() {
    assertEquals(List.of("short"), TextFit.fit("short", 9, 2, CHARS));
  }
}
