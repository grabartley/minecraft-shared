package com.grahambartley.shared.skills.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerHeadingTest {

  @Test
  @DisplayName("Forward and back come before left and right, and opposite keys cancel out")
  void of() {
    assertEquals(PowerHeading.NONE, PowerHeading.of(false, false, false, false));
    assertEquals(PowerHeading.FORWARD, PowerHeading.of(true, false, true, false));
    assertEquals(PowerHeading.BACK, PowerHeading.of(false, true, false, false));
    assertEquals(PowerHeading.LEFT, PowerHeading.of(true, true, true, false));
    assertEquals(PowerHeading.RIGHT, PowerHeading.of(false, false, false, true));
    assertEquals(PowerHeading.NONE, PowerHeading.of(true, true, true, true));
  }
}
