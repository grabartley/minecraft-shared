package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HolderSpeedTest {

  @Test
  @DisplayName("a gun that keeps full speed changes nothing")
  void fullSpeed() {
    assertTrue(HolderSpeed.change(1.0).isEmpty());
  }

  @ParameterizedTest(name = "{0} of full speed: {1}")
  @CsvSource({"0.9, -0.1", "0.5, -0.5", "1.2, 0.2"})
  @DisplayName("the holder's speed is multiplied by the gun's holder speed")
  void change(final double factor, final double change) {
    assertEquals(change, HolderSpeed.change(factor).orElseThrow(), 1.0E-9);
  }

  @ParameterizedTest(name = "aimed speed {0} at share {1}: {2}")
  @CsvSource({"0.6, 0, 1", "0.6, 1, 0.6", "0.6, 0.5, 0.8", "1, 1, 1", "0.4, 2, 0.4"})
  @DisplayName("raising the gun slows the holder evenly to the aimed speed")
  void aimed(final double aimedSpeed, final double share, final double factor) {
    assertEquals(factor, HolderSpeed.aimed(aimedSpeed, share), 1.0E-9);
  }

  @Test
  @DisplayName("the speed change has one id, so it replaces itself rather than stacking")
  void oneModifier() {
    assertEquals("gb_guns:holder_speed", HolderSpeed.MODIFIER.toString());
  }
}
