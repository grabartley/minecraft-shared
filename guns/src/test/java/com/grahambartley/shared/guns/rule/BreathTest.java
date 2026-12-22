package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
  @DisplayName("letting go early starts a shorter recovery, so tapping cannot hold it forever")
  void earlyRelease() {
    final Breath breath = new Breath();
    held(breath, true, 50);
    held(breath, false, 1);
    assertEquals(30, breath.recovering());
    assertEquals(0, held(breath, true, 29));
    assertTrue(breath.tick(true, BREATH, RECOVERY));
  }

  @ParameterizedTest(name = "held {0}: {1} ticks")
  @CsvSource({"1, 1", "50, 30", "99, 60", "100, 60", "200, 60"})
  @DisplayName("recovery grows with how long the breath was held")
  void recovery(final int held, final int recovery) {
    assertEquals(recovery, Breath.recovery(held, BREATH, RECOVERY));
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
