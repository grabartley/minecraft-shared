package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShakeTest {

  @ParameterizedTest(name = "recoil {0} at {1}: {2} degrees")
  @CsvSource({"2, 1, 0.2", "12, 1, 1.2", "12, 0.5, 0.6", "12, 0, 0", "0, 1, 0", "50, 10, 3"})
  @DisplayName("a shot shakes by its recoil and the gun's shake, up to 3 degrees")
  void shot(final double recoil, final double scale, final float degrees) {
    final Shake shake = Shake.shot(recoil, scale);
    assertEquals(degrees, shake.degrees(), 1.0E-6F);
    assertEquals(degrees == 0.0F, shake.still());
    assertEquals(6, shake.ticks());
  }

  @ParameterizedTest(name = "{0} blocks from a blast of {1}: {2} degrees")
  @CsvSource({"0, 4, 3", "12, 4, 1.5", "24, 4, 0", "90, 4, 0", "3, 1, 1.5", "0, 0, 0"})
  @DisplayName("a blast shakes most at its centre and not at all 6 blocks away per power")
  void blast(final double distance, final double power, final float degrees) {
    assertEquals(degrees, Shake.blast(distance, power).degrees(), 1.0E-6F);
  }

  @Test
  @DisplayName("a blast shakes for longer than a shot")
  void lasts() {
    assertEquals(14, Shake.blast(1.0, 4.0).ticks());
  }
}
