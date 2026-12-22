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
    hold.tick(true, false);
    assertTrue(hold.holds(true, false));
    hold.tick(true, true);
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
    hold.tick(false, false);
    assertFalse(hold.holds(true, false));
  }

  @Test
  @DisplayName("a reset forgets the pull and the wait")
  void resets() {
    final SprintHold hold = new SprintHold();
    hold.pull();
    hold.reset();
    assertFalse(hold.pulled());
    assertFalse(hold.holds(true, false));
  }
}
