package com.grahambartley.shared.guns.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AimStateTest {

  @Test
  @DisplayName("a new holder lowers the aim and says so only when it was wanted")
  void newHolderLowers() {
    final AimState state = new AimState();
    final Object first = new Object();
    final Object respawned = new Object();
    assertFalse(state.follow(first));
    state.want(true);
    assertFalse(state.follow(first));
    assertTrue(state.wanted());
    assertTrue(state.follow(respawned));
    assertFalse(state.wanted());
    assertEquals(0.0, state.share());
    assertFalse(state.follow(respawned));
  }

  @Test
  @DisplayName("losing the holder lowers a wanted aim")
  void noHolder() {
    final AimState state = new AimState();
    state.follow(new Object());
    state.want(true);
    assertTrue(state.follow(null));
    assertFalse(state.active());
    assertFalse(state.follow(null));
  }

  @Test
  @DisplayName("breath held with the gun lowered steadies nothing")
  void steadyNeedsAim() {
    final AimState state = new AimState();
    state.want(true);
    state.steady(true);
    assertFalse(state.steadying());
  }
}
