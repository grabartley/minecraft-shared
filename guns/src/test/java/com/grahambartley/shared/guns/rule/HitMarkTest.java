package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HitMarkTest {

  @ParameterizedTest(name = "{0} health to {1}, alive {2}, head {3}: {4}")
  @CsvSource({
    "20, 15, true, false, HIT",
    "20, 15, true, true, HEADSHOT",
    "5, 0, false, false, KILL",
    "5, 0, false, true, KILL",
    "20, 20, true, true, ",
    "20, 22, true, false, ",
    "0, 0, false, false, "
  })
  @DisplayName("a kill beats a headshot, and a shot that did no harm marks nothing")
  void of(
      final float before,
      final float after,
      final boolean alive,
      final boolean head,
      final HitMark mark) {
    assertEquals(Optional.ofNullable(mark), HitMark.of(before, after, alive, head));
  }

  @ParameterizedTest(name = "{0} and {1}: {2}")
  @CsvSource({
    "HIT, HEADSHOT, HEADSHOT",
    "KILL, HIT, KILL",
    "HEADSHOT, KILL, KILL",
    ", HIT, HIT",
    "HIT, , HIT",
    ", , "
  })
  @DisplayName("the strongest of two marks is shown")
  void strongest(final HitMark one, final HitMark other, final HitMark shown) {
    assertEquals(
        Optional.ofNullable(shown),
        HitMark.strongest(Optional.ofNullable(one), Optional.ofNullable(other)));
  }
}
