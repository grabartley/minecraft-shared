package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PressedPowerTest {

  @Test
  @DisplayName("A shaky click stays a click and a real move starts a drag")
  void moved() {
    final PressedPower pressed = new PressedPower(id("dash"), 100, 50);
    assertFalse(pressed.isMovedTo(100, 50));
    assertFalse(pressed.isMovedTo(102, 48));
    assertTrue(pressed.isMovedTo(103, 53));
    assertTrue(pressed.isMovedTo(96, 50));
  }
}
