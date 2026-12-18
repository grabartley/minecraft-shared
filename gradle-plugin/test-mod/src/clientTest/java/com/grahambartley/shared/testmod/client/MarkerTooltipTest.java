package com.grahambartley.shared.testmod.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MarkerTooltipTest {

  @Test
  void oneMarkerReadsAsASingleItem() {
    assertEquals("One marker", MarkerTooltip.line(1));
  }

  @Test
  void aStackReadsAsACount() {
    assertEquals("16 markers", MarkerTooltip.line(16));
  }
}
