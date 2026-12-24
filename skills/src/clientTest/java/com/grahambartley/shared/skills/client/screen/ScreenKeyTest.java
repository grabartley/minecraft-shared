package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenKeyTest {

  private final ScreenKey key = new ScreenKey();

  @Test
  @DisplayName("a press opens the screen once")
  void press() {
    key.press();
    assertTrue(key.opens(true, false));
    assertFalse(key.opens(true, false));
  }

  @Test
  @DisplayName("the repeats of a held key open nothing after its press closed the screen")
  void repeatsAfterClosing() {
    key.press();
    assertTrue(key.takePress());
    assertFalse(key.opens(true, false));
  }

  @Test
  @DisplayName("the repeats of the key that opened the screen do not close it")
  void repeatsAfterOpening() {
    key.press();
    assertTrue(key.opens(true, false));
    assertFalse(key.takePress());
  }

  @Test
  @DisplayName("a second press right after the one that closed the screen opens it again")
  void secondPress() {
    key.press();
    assertTrue(key.takePress());
    key.press();
    assertTrue(key.opens(true, false));
  }

  @Test
  @DisplayName("a press that another key or screen took does not wait for the next tick")
  void takenElsewhere() {
    key.press();
    assertFalse(key.opens(false, false));
    assertFalse(key.opens(true, false));
  }

  @Test
  @DisplayName("a mouse button never repeats, so each of its presses opens the screen")
  void mouseButton() {
    assertTrue(key.opens(true, true));
    assertFalse(key.opens(false, true));
  }
}
