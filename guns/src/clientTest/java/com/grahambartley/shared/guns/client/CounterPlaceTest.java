package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CounterPlaceTest {

  @ParameterizedTest(name = "{0} wide, right {1}, main hand {2}, indicator {3}: {4}, {5} wide")
  @CsvSource({
    "427, true, true, false, 310, 115",
    "427, true, true, true, 334, 91",
    "427, false, false, false, 87, 85",
    "320, true, true, false, 257, 61",
    "320, false, false, false, 34, 32"
  })
  @DisplayName("the counter starts clear of the hotbar, the attack indicator and the other hand")
  void place(
      final int screen,
      final boolean right,
      final boolean mainHand,
      final boolean indicator,
      final int edge,
      final int width) {
    assertEquals(
        new CounterPlace(edge, width, right), CounterPlace.of(screen, right, mainHand, indicator));
  }

  @ParameterizedTest(name = "right {0}: {1}")
  @CsvSource({"true, 10", "false, -50"})
  @DisplayName("the left counter is a mirror of the right one, growing away from the hotbar")
  void at(final boolean right, final int left) {
    assertEquals(left, new CounterPlace(100, 80, right).at(10, 40));
  }

  @ParameterizedTest(name = "{0} wide in {1}: {2}")
  @CsvSource({"40, 80, 1", "80, 80, 1", "160, 80, 0.5", "40, -5, 0", "0, 0, 1"})
  @DisplayName("text shrinks only when it does not fit")
  void fit(final int text, final float space, final float scale) {
    assertEquals(scale, CounterPlace.fit(text, space), 1.0E-6F);
  }

  @ParameterizedTest(name = "right handed {0}, main hand {1}: on the right {2}")
  @CsvSource({"true, true, true", "true, false, false", "false, true, false", "false, false, true"})
  @DisplayName("each counter sits on the side of the hand that holds its gun")
  void side(final boolean rightHanded, final boolean mainHand, final boolean right) {
    assertEquals(right, CounterPlace.onRight(rightHanded, mainHand));
  }
}
