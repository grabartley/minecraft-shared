package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CleaningPressTest {

  @Test
  @DisplayName("a press that has cleaned nothing can be used")
  void unused() {
    final CleaningPress press = new CleaningPress();
    press.tick(true, false);
    assertFalse(press.spent());
  }

  @Test
  @DisplayName("a press that cleaned a gun is spent until the key is let go")
  void spentUntilLetGo() {
    final CleaningPress press = new CleaningPress();
    press.tick(true, true);
    press.tick(true, false);
    assertTrue(press.spent());
    press.tick(false, false);
    assertFalse(press.spent());
    press.tick(true, false);
    assertFalse(press.spent());
  }

  @Test
  @DisplayName("letting go part way through a cleaning frees the next press")
  void letGoEarly() {
    final CleaningPress press = new CleaningPress();
    press.tick(true, true);
    press.tick(false, true);
    assertFalse(press.spent());
  }
}
