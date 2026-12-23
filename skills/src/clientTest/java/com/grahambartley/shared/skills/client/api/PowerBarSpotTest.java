package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerBarSpotTest {

  @Test
  @DisplayName("slots run right across a row and down a column")
  void slots() {
    final PowerBarSpot row = new PowerBarSpot(10, 20, true);
    final PowerBarSpot column = new PowerBarSpot(10, 20, false);
    assertEquals(54, row.slotX(2));
    assertEquals(20, row.slotY(2));
    assertEquals(10, column.slotX(2));
    assertEquals(64, column.slotY(2));
  }
}
