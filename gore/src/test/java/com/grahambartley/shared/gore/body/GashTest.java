package com.grahambartley.shared.gore.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GashTest {

  @ParameterizedTest(name = "opened {0} for {1}, at {2}: {3}")
  @CsvSource({
    "10, 5, 10, true",
    "10, 5, 14, true",
    "10, 5, 15, false",
    "10, 5, 9, false",
    "10, 0, 10, false"
  })
  @DisplayName("a gash bleeds from when it opens for its length")
  void bleeding(final long opened, final int ticks, final long now, final boolean bleeding) {
    assertEquals(bleeding, Gash.open(opened, ticks).bleeding(now));
  }

  @ParameterizedTest(name = "closed at {0}: bleeding after {1}")
  @CsvSource({"12, false", "30, false"})
  @DisplayName("a closed gash stops bleeding and keeps when it opened")
  void closed(final long now, final boolean bleeding) {
    final Gash closed = Gash.open(10L, 100).closed(now);
    assertEquals(bleeding, closed.bleeding(now));
    assertEquals(10L, closed.openedAt());
  }

  @ParameterizedTest(name = "{0} ticks open as {1}")
  @CsvSource({"-5, 0", "240, 240"})
  @DisplayName("a gash never opens for a negative time")
  void neverNegative(final int ticks, final int kept) {
    assertEquals(kept, Gash.open(0L, ticks).ticks());
  }
}
