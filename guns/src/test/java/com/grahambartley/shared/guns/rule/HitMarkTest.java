package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HitMarkTest {

  @ParameterizedTest(name = "alive {0} then {1}, hurt {2}, head {3}: {4}")
  @CsvSource({
    "true, true, true, false, HIT",
    "true, true, true, true, HEADSHOT",
    "true, false, true, false, KILL",
    "true, false, true, true, KILL",
    "true, false, false, false, KILL",
    "true, true, false, true, ",
    "false, false, true, false, "
  })
  @DisplayName("a kill beats a headshot, and a shot that did no harm marks nothing")
  void of(
      final boolean before,
      final boolean after,
      final boolean hurt,
      final boolean head,
      final HitMark mark) {
    assertEquals(Optional.ofNullable(mark), HitMark.of(before, after, hurt, head));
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
