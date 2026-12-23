package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShownTimeTest {

  private static ShownTime ticked(final ShownTime time, final int ticks) {
    for (int tick = 0; tick < ticks; tick++) {
      time.tick();
    }
    return time;
  }

  @ParameterizedTest(name = "first seen at {0}, {1} ticks on at {2}: {3} gone, over {4}")
  @CsvSource({
    "0.0, 0, 0.0, 0.0, false",
    "0.0, 1, 0.0, 0.5, false",
    "0.0, 2, 0.0, 1.0, true",
    "0.5, 2, 0.0, 0.75, false",
    "0.5, 2, 0.5, 1.0, true",
    "0.5, 9, 0.0, 1.0, true"
  })
  @DisplayName("it is shown for its whole time from the first frame that shows it")
  void share(
      final float firstSeen,
      final int ticks,
      final float tickDelta,
      final float share,
      final boolean over) {
    final ShownTime time = new ShownTime(2);
    time.see(firstSeen);
    ticked(time, ticks);
    assertEquals(share, time.share(tickDelta));
    assertEquals(over, time.over(tickDelta));
  }

  @ParameterizedTest(name = "{0} ticks before the first frame: over {1}")
  @CsvSource({"1, false", "10, false", "11, true"})
  @DisplayName("it waits for a slow frame, and is dropped when nothing ever shows it")
  void unseen(final int ticks, final boolean over) {
    assertEquals(over, ticked(new ShownTime(2), ticks).over(0.0F));
  }

  @Test
  @DisplayName("only the first frame starts its time")
  void firstFrame() {
    final ShownTime time = new ShownTime(2);
    time.see(0.0F);
    ticked(time, 1).see(0.0F);
    assertEquals(0.5F, time.share(0.0F));
  }
}
