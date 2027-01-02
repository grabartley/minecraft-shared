package com.grahambartley.shared.hud.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PlayClockTest {

  private long now = 5_000;
  private final PlayClock clock = new PlayClock(() -> now);

  @ParameterizedTest
  @CsvSource({"0, 0, 0.0", "10, 0, 0.01", "2500, 0, 2.5", "1000, 60000, 1.0", "0, 60000, 0.0"})
  void countsTheTimePlayedAndLeavesOutTheTimePaused(
      final long playing, final long paused, final double seconds) {
    now += playing;
    clock.advance(false);
    now += paused;
    clock.advance(true);
    clock.advance(false);
    assertEquals(seconds, clock.seconds());
    now += 40;
    clock.restart();
    clock.advance(false);
    assertEquals(0.0, clock.seconds());
  }
}
