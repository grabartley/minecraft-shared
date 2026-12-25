package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CounterRoomTest {

  @Test
  @DisplayName("a full size counter on the right takes 37 pixels")
  void fullSize() {
    assertEquals(37, CounterRoom.onRight(List.of(CounterPlace.of(640, true, true, false))));
  }

  @Test
  @DisplayName("a counter shrunk to fit a narrow window takes less")
  void shrunk() {
    assertEquals(25, CounterRoom.onRight(List.of(CounterPlace.of(320, true, true, true))));
  }

  @Test
  @DisplayName("a counter on the left takes nothing, and neither does none at all")
  void notThere() {
    assertEquals(0, CounterRoom.onRight(List.of(CounterPlace.of(640, false, true, false))));
    assertEquals(0, CounterRoom.onRight(List.of()));
  }

  @Test
  @DisplayName("subtitles clear the top of a counter on the right and otherwise stay put")
  void subtitleLift() {
    final int bottomRow =
        CounterRoom.SUBTITLES_BOTTOM + CounterRoom.subtitleLift(CounterPanel.HEIGHT);
    assertTrue(bottomRow > CounterPanel.HEIGHT);
    assertEquals(0, CounterRoom.subtitleLift(0));
  }
}
