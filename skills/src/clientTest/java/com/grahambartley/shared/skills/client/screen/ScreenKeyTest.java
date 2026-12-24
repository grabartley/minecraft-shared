package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenKeyTest {

  private final ScreenKey key = new ScreenKey();

  @Test
  @DisplayName("a press opens the screen, and nothing opens it without one")
  void press() {
    assertTrue(key.opens(true, true));
    assertFalse(key.opens(false, false));
  }

  @Test
  @DisplayName("holding the key that closed the screen does not open it again")
  void heldAfterClosing() {
    key.closedTheScreen();
    assertFalse(key.opens(true, true));
    assertFalse(key.opens(true, true));
  }

  @Test
  @DisplayName("the key opens the screen again once it has been let go")
  void letGo() {
    key.closedTheScreen();
    assertFalse(key.opens(false, false));
    assertTrue(key.opens(true, true));
  }
}
