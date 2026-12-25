package com.grahambartley.shared.gore.sever;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.registry.DynamicRegistryManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BodyZoneDataTest {

  @Test
  @DisplayName("with no zone data loaded the built-in zones are used")
  void fallsBack() {
    assertEquals(BodyZones.DEFAULT, BodyZoneData.zones(DynamicRegistryManager.EMPTY));
  }
}
