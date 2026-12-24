package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CounterRoomTest {

  @Test
  @DisplayName("a counter on the right takes 37 pixels from the bottom, and none takes nothing")
  void onRight() {
    assertEquals(37, CounterRoom.onRight(true));
    assertEquals(0, CounterRoom.onRight(false));
  }
}
