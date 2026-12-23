package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CardAnchorTest {

  @Test
  @DisplayName("The pointer is an anchor with no width, a little above itself")
  void mouse() {
    assertEquals(new CardAnchor(40, 40, 58), CardAnchor.mouse(40, 70));
  }
}
