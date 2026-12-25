package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SprintHoldTest {

  @Test
  @DisplayName("nothing pressed holds no sprint")
  void idle() {
    assertFalse(new SprintHold().holds(true, false));
  }

  @ParameterizedTest(name = "ready {0}: holds {1}")
  @CsvSource({"false, true", "true, true"})
  @DisplayName("a held trigger holds the sprint whether or not the gun is ready")
  void held(final boolean ready, final boolean holds) {
    final SprintHold hold = new SprintHold();
    hold.pull();
    assertEquals(holds, hold.holds(true, ready));
  }

  @Test
  @DisplayName("a released trigger keeps holding the sprint until the gun is ready")
  void waitsForReady() {
    final SprintHold hold = new SprintHold();
    hold.pull();
    hold.release();
    hold.tick(true, false, false);
    assertTrue(hold.holds(true, false));
    hold.tick(true, true, false);
    assertFalse(hold.holds(true, true));
    assertFalse(hold.holds(true, false));
  }

  @Test
  @DisplayName("losing the gun drops the hold and the wait")
  void losingTheGun() {
    final SprintHold hold = new SprintHold();
    hold.pull();
    hold.release();
    assertFalse(hold.holds(false, false));
    hold.tick(false, false, false);
    assertFalse(hold.holds(true, false));
  }

  @ParameterizedTest(name = "gun up {0} ticks after the sprint, a gun in the main hand {1}")
  @CsvSource({"1, false", "3, false", "4, true", "7, false", "3, true"})
  @DisplayName("held use holds the sprint from the off hand gun's refused shot until it fires")
  void offHandHolds(final int up, final boolean controls) {
    final SprintHold hold = new SprintHold();
    for (int tick = 0; tick < up; tick += GunInput.USE_COOLDOWN) {
      hold.offHandUsed(true);
      for (int left = 0; left < GunInput.USE_COOLDOWN; left++) {
        hold.tick(controls, true, true);
        assertTrue(hold.holds(controls, true));
      }
    }
    hold.offHandUsed(false);
    assertFalse(hold.holds(controls, true));
  }

  @Test
  @DisplayName("letting go of use lets the sprint start again")
  void offHandReleased() {
    final SprintHold hold = new SprintHold();
    hold.offHandUsed(true);
    hold.tick(false, false, false);
    hold.tick(false, false, true);
    assertFalse(hold.holds(false, false));
  }

  @Test
  @DisplayName("a reset forgets the pull and the wait")
  void resets() {
    final SprintHold hold = new SprintHold();
    hold.pull();
    hold.offHandUsed(true);
    hold.reset();
    assertFalse(hold.pulled());
    assertFalse(hold.holds(true, false));
  }
}
