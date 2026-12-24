package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerBarSpaceTest {

  @Test
  @DisplayName("taking room from the bottom only makes the space less high")
  void withoutBottom() {
    assertEquals(
        new PowerBarSpace(640, 320, 4, true, false),
        new PowerBarSpace(640, 360, 4, true, false).withoutBottom(40));
  }
}
