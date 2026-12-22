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
      share = LoweredGun.step(share, true, 1.0F);
      assertEquals(tick / (float) LoweredGun.LOWER_TICKS, share, CLOSE);
    }
    share = LoweredGun.step(share, true, 1.0F);
    assertEquals(1.0F, share, CLOSE);
    assertEquals(1.0F, LoweredGun.step(share, true, 1.0F), CLOSE);
  }

  @ParameterizedTest(name = "recovery {0}: share {1}")
  @CsvSource({"1.0, 1.0", "0.75, 0.75", "0.25, 0.25", "0.0, 0.0"})
  @DisplayName("after a sprint a fully lowered gun comes up with the sprint to fire time")
  void raises(final float recovery, final float share) {
    assertEquals(share, LoweredGun.step(1.0F, false, recovery), CLOSE);
  }

  @ParameterizedTest(name = "recovery {0}: share {1}")
  @CsvSource({"1.0, 0.5", "0.75, 0.5", "0.5, 0.5", "0.25, 0.25", "0.0, 0.0"})
  @DisplayName("a gun lowered part way waits until the sprint to fire time catches up with it")
  void partlyLoweredWaits(final float recovery, final float share) {
    assertEquals(share, LoweredGun.step(0.5F, false, recovery), CLOSE);
  }

  @Test
  @DisplayName("a raised gun keeps the pose vanilla gives it")
  void raisedKeepsVanilla() {
    final LoweredGun.Pose pose = LoweredGun.pose(0.0F, true);
    assertEquals(0.0F, pose.rise(), CLOSE);
    assertEquals(0.0F, pose.pitch(), CLOSE);
    assertEquals(0.0F, pose.yaw(), CLOSE);
    assertEquals(0.0F, pose.roll(), CLOSE);
  }

  @Test
  @DisplayName("a fully lowered gun takes the whole sprint pose")
  void fullyLowered() {
    assertEquals(LoweredGun.LOWERED, LoweredGun.pose(1.0F, true));
  }

  @Test
  @DisplayName("in the left hand the gun turns and cants the other way")
  void leftHandMirrors() {
    final LoweredGun.Pose right = LoweredGun.pose(1.0F, true);
    final LoweredGun.Pose left = LoweredGun.pose(1.0F, false);
    assertEquals(right.rise(), left.rise(), CLOSE);
    assertEquals(right.pitch(), left.pitch(), CLOSE);
    assertEquals(-right.yaw(), left.yaw(), CLOSE);
    assertEquals(-right.roll(), left.roll(), CLOSE);
  }

  @ParameterizedTest(name = "lowered {0}: eased {1}")
  @CsvSource({"0.25, 0.15625", "0.5, 0.5", "0.75, 0.84375"})
  @DisplayName("the pose eases in and out rather than moving at a constant rate")
  void eases(final float lowered, final float eased) {
    assertEquals(LoweredGun.LOWERED.pitch() * eased, LoweredGun.pose(lowered, true).pitch(), CLOSE);
  }
}
