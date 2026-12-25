package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConfigScreenTest {

  @Test
  @DisplayName("world rows hide with no world and are read only for players who cannot edit")
  void access() {
    assertEquals(ConfigScreen.Access.NO_WORLD, ConfigScreen.Access.of(false, true));
    assertEquals(ConfigScreen.Access.READ_ONLY, ConfigScreen.Access.of(true, false));
    assertEquals(ConfigScreen.Access.EDITABLE, ConfigScreen.Access.of(true, true));
  }
}
