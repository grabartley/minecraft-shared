package com.grahambartley.shared.awareness.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HudPartsTest {

  @Test
  void showsBothWhenTheHudIsUpAndBothAreOn() {
    assertEquals(new HudParts(true, true), HudParts.of(false, false, true, true));
  }

  @ParameterizedTest
  @CsvSource({"true, false", "false, true", "true, true"})
  void hidesBothWithTheHudOrTheDebugScreen(final boolean hudHidden, final boolean debugScreen) {
    final HudParts parts = HudParts.of(hudHidden, debugScreen, true, true);
    assertFalse(parts.any());
  }

  @ParameterizedTest
  @CsvSource({"true, false", "false, true", "false, false"})
  void showsOnlyThePartsThePlayerTurnedOn(final boolean wedges, final boolean markers) {
    final HudParts parts = HudParts.of(false, false, wedges, markers);
    assertEquals(new HudParts(wedges, markers), parts);
    assertEquals(wedges || markers, parts.any());
  }

  @Test
  void anyIsTrueWhenOnePartShows() {
    assertTrue(new HudParts(false, true).any());
  }
}
