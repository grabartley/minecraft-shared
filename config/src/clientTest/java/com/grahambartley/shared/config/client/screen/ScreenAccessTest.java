package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenAccessTest {

  @Test
  @DisplayName("world rows hide with no world and are read only for players who cannot edit")
  void access() {
    assertEquals(ScreenAccess.NO_WORLD, ScreenAccess.of(false, true));
    assertEquals(ScreenAccess.READ_ONLY, ScreenAccess.of(true, false));
    assertEquals(ScreenAccess.EDITABLE, ScreenAccess.of(true, true));
  }
}
