package com.grahambartley.shared.menus.client.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.client.gui.ScreenRect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PanelPlaceTest {

  @ParameterizedTest(name = "a {0} by {1} window, a station {2} wide, open: {3}")
  @CsvSource({
    "480, 270, 176, true,  80,  52, 229, false",
    "480, 270, 176, false, 166, 52, 152, false",
    "379, 240, 176, true,  30,  37, 178, false",
    "378, 240, 176, true,  115, 37, 101, true",
    "320, 240, 176, true,  86,  37, 72,  true",
    "320, 240, 176, false, 86,  37, 72,  false",
    "480, 270, 200, true,  68,  52, 217, false",
    "402, 240, 200, true,  127, 37, 101, true",
  })
  void sitsWhereVanillaPutsIt(
      final int windowWidth,
      final int windowHeight,
      final int stationWidth,
      final boolean open,
      final int left,
      final int top,
      final int stationLeft,
      final boolean covers) {
    assertEquals(
        new PanelPlace(left, top, stationLeft, covers),
        PanelPlace.of(windowWidth, windowHeight, stationWidth, open));
  }

  @Test
  void itsBoundsTakeInTheTabsAndTheButtonBesideIt() {
    assertEquals(new ScreenRect(48, 52, 179, 166), PanelPlace.of(480, 270, 176, true).bounds());
    assertEquals(new ScreenRect(54, 37, 201, 166), PanelPlace.of(320, 240, 176, true).bounds());
  }
}
