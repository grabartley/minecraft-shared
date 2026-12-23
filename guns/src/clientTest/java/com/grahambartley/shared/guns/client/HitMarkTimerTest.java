package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.rule.HitMark;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HitMarkTimerTest {

  private static HitMarkTimer after(final HitMark mark, final int ticks) {
    final HitMarkTimer timer = new HitMarkTimer();
    timer.show(mark);
    for (int tick = 0; tick < ticks; tick++) {
      timer.tick();
    }
    return timer;
  }

  @ParameterizedTest(name = "after {0} ticks: shown {1}")
  @CsvSource({"0, true", "5, true", "6, false", "9, false"})
  @DisplayName("a mark shows for 6 ticks")
  void lasts(final int ticks, final boolean shown) {
    assertEquals(shown, after(HitMark.HIT, ticks).shown().isPresent());
  }

  @ParameterizedTest(name = "{0} then {1}: {2}")
  @CsvSource({"HIT, KILL, KILL", "KILL, HIT, KILL", "HEADSHOT, HIT, HEADSHOT", "HIT, HIT, HIT"})
  @DisplayName("a weaker mark never covers a stronger one")
  void stronger(final HitMark first, final HitMark second, final HitMark shown) {
    final HitMarkTimer timer = after(first, 3);
    timer.show(second);
    assertEquals(Optional.of(shown), timer.shown());
  }

  @ParameterizedTest(name = "{0} then {1}, 5 ticks later: shown {2}")
  @CsvSource({"HIT, HIT, true", "HIT, KILL, true", "KILL, HIT, false"})
  @DisplayName("a mark as strong or stronger starts the time again")
  void again(final HitMark first, final HitMark second, final boolean shown) {
    final HitMarkTimer timer = after(first, 3);
    timer.show(second);
    for (int tick = 0; tick < 5; tick++) {
      timer.tick();
    }
    assertEquals(shown, timer.shown().isPresent());
  }
}
