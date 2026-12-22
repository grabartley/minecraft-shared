package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LoweredGunTest {

  private static final float CLOSE = 1.0E-6F;

  @Test
  @DisplayName("starting a sprint lowers the gun fully in a few ticks")
  void lowers() {
    float share = 0.0F;
    for (int tick = 1; tick < LoweredGun.LOWER_TICKS; tick++) {
      share = LoweredGun.step(share, true, 10);
      assertEquals(tick / (float) LoweredGun.LOWER_TICKS, share, CLOSE);
    }
    share = LoweredGun.step(share, true, 10);
    assertEquals(1.0F, share, CLOSE);
    assertEquals(1.0F, LoweredGun.step(share, true, 10), CLOSE);
  }

  @ParameterizedTest(name = "sprint to fire {0}: up after {0} ticks")
  @CsvSource({"1", "4", "10"})
  @DisplayName("after a sprint the gun comes back up over the gun's sprint to fire time")
  void raises(final int rising) {
    float share = 1.0F;
    for (int tick = 1; tick < rising; tick++) {
      share = LoweredGun.step(share, false, rising);
      assertEquals(1.0F - tick / (float) rising, share, CLOSE);
    }
    assertEquals(0.0F, LoweredGun.step(share, false, rising), CLOSE);
  }

  @Test
  @DisplayName("a raised gun leaves the hand where vanilla puts it")
  void raisedKeepsVanilla() {
    LoweredGun.reset();
    assertEquals(0.3F, LoweredGun.equip(0.3F, 0.5F), CLOSE);
  }
}
