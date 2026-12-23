package com.grahambartley.shared.journal.client.page;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PageMouseTest {

  @Test
  @DisplayName("where the book sits on the screen is taken off the position Patchouli gives")
  void of() {
    assertEquals(new PageMouse(12, 40), PageMouse.of(OpenBooks.at(149, 70), 161, 110));
  }

  @ParameterizedTest(name = "{0}, {1}: {2}")
  @CsvSource({
    "0, 0, true",
    "115.5, 155.5, true",
    "-0.5, 10, false",
    "116, 10, false",
    "10, -0.5, false",
    "10, 156, false"
  })
  @DisplayName("a position is on the page up to its far edges")
  void within(final double x, final double y, final boolean expected) {
    assertEquals(expected, new PageMouse(x, y).within(116, 156));
  }
}
