package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BreathTest {

  private static final int BREATH = 100;
  private static final int RECOVERY = 60;

  private static int held(final Breath breath, final boolean wanted, final int ticks) {
    int held = 0;
    for (int tick = 0; tick < ticks; tick++) {
      if (breath.tick(wanted, BREATH, RECOVERY)) {
        held++;
      }
    }
    return held;
  }

  @Test
  @DisplayName("holding sneak holds the breath for up to 5 seconds, then the sway returns")
  void holdsUpToFiveSeconds() {
    final Breath breath = new Breath();
    assertEquals(BREATH, held(breath, true, BREATH + 1));
    assertFalse(breath.holding());
    assertEquals(RECOVERY, breath.recovering());
  }

  @Test
  @DisplayName("after running out, the breath cannot be held again for 3 seconds")
  void recoversForThreeSeconds() {
    final Breath breath = new Breath();
    held(breath, true, BREATH + 1);
    assertEquals(0, held(breath, false, 1));
    assertEquals(0, held(breath, true, RECOVERY - 2));
    held(breath, false, 1);
    assertTrue(breath.tick(true, BREATH, RECOVERY));
  }

  @Test
  @DisplayName("still holding sneak after running out does not hold the breath again")
  void needsAFreshPress() {
    final Breath breath = new Breath();
    assertEquals(BREATH, held(breath, true, BREATH + RECOVERY + 20));
  }

  @Test
  @DisplayName("letting go early still needs the full recovery before the next hold")
  void earlyRelease() {
    final Breath breath = new Breath();
    held(breath, true, 10);
    held(breath, false, 1);
    assertEquals(RECOVERY, breath.recovering());
    assertEquals(0, held(breath, true, RECOVERY - 1));
    assertTrue(breath.tick(true, BREATH, RECOVERY));
  }

  @Test
  @DisplayName("leaving the scope mid hold starts the same recovery as letting go")
  void leavingTheScope() {
    final Breath breath = new Breath();
    held(breath, true, 99);
    breath.rest();
    assertFalse(breath.holding());
    assertEquals(RECOVERY, breath.recovering());
    assertEquals(0, held(breath, true, RECOVERY - 1));
  }

  @Test
  @DisplayName("out of the scope the recovery keeps counting down with the gun's own time")
  void restsOutOfTheScope() {
    final Breath breath = new Breath();
    held(breath, true, 50);
    for (int tick = 0; tick < RECOVERY; tick++) {
      breath.rest();
    }
    assertEquals(1, breath.recovering());
    breath.rest();
    assertEquals(0, breath.recovering());
    assertTrue(breath.tick(true, BREATH, RECOVERY));
  }

  @Test
  @DisplayName("resting with no breath held starts no recovery")
  void releaseWithoutHold() {
    final Breath breath = new Breath();
    breath.rest();
    assertEquals(0, breath.recovering());
    assertTrue(breath.tick(true, BREATH, RECOVERY));
  }

  @Test
  @DisplayName("a reset forgets the breath")
  void resets() {
    final Breath breath = new Breath();
    held(breath, true, BREATH + 1);
    breath.reset();
    assertEquals(0, breath.recovering());
    assertTrue(breath.tick(true, BREATH, RECOVERY));
  }
}
