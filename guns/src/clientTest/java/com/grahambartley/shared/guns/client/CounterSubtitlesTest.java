package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CounterSubtitlesTest {

  @Test
  @DisplayName("subtitles clear the top of a counter on the right and otherwise stay put")
  void lift() {
    final int bottomRow =
        CounterSubtitles.VANILLA_BOTTOM + CounterSubtitles.lift(CounterPanel.HEIGHT);
    assertTrue(bottomRow > CounterPanel.HEIGHT);
    assertEquals(0, CounterSubtitles.lift(0));
  }
}
