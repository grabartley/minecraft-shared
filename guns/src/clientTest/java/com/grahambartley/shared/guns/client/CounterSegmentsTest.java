package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CounterSegmentsTest {

  private static final int WIDTH = CounterPanel.WIDTH;

  @ParameterizedTest(name = "capacity {0}: {1} segments of {2}")
  @CsvSource({"0, 1, 1", "1, 1, 1", "12, 12, 1", "19, 19, 1", "30, 15, 2", "45, 15, 3"})
  @DisplayName("each segment is one round, or a few when one each would not fit")
  void count(final int capacity, final int count, final int each) {
    final CounterSegments segments = CounterSegments.of(capacity, WIDTH);
    assertEquals(count, segments.count());
    assertEquals(each, segments.roundsEach());
  }

  @ParameterizedTest(name = "{1} of {0}: {2} lit")
  @CsvSource({"12, 0, 0", "12, 5, 5", "12, 13, 12", "30, 1, 1", "30, 30, 15", "30, 29, 15"})
  @DisplayName("a segment stays lit until its last round is gone")
  void lit(final int capacity, final int loaded, final int lit) {
    assertEquals(lit, CounterSegments.of(capacity, WIDTH).lit(loaded));
  }

  @ParameterizedTest(name = "capacity {0}")
  @ValueSource(ints = {1, 5, 6, 12, 17, 28, 30, 45, 60, 100})
  @DisplayName("the segments fill the whole bar, each wide enough to see, with a gap between")
  void fillsTheBar(final int capacity) {
    final CounterSegments segments = CounterSegments.of(capacity, WIDTH);
    assertEquals(0, segments.start(0));
    assertEquals(WIDTH, segments.end(segments.count() - 1));
    for (int segment = 0; segment < segments.count(); segment++) {
      assertTrue(segments.end(segment) - segments.start(segment) >= CounterSegments.NARROWEST);
      assertEquals(segments.end(segment) + CounterSegments.GAP, segments.start(segment + 1));
    }
  }
}
