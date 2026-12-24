package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenKeyTest {

  private final ScreenKey key = new ScreenKey();

  @Test
  @DisplayName("a press takes effect")
  void press() {
    key.press();
    assertTrue(key.takesEffect());
  }

  @Test
  @DisplayName("the repeats of a held key do nothing more")
  void repeats() {
    key.press();
    assertTrue(key.takesEffect());
    key.repeat();
    assertFalse(key.takesEffect());
    key.repeat();
    assertFalse(key.takesEffect());
  }

  @Test
  @DisplayName("a second press takes effect even when repeats of the first came with it")
  void secondPress() {
    key.repeat();
    key.press();
    assertTrue(key.takesEffect());
  }

  @Test
  @DisplayName("a press that did not come from the keyboard takes effect, also after a held key")
  void notFromTheKeyboard() {
    assertTrue(key.takesEffect());
    key.repeat();
    assertFalse(key.takesEffect());
    assertTrue(key.takesEffect());
  }
}
