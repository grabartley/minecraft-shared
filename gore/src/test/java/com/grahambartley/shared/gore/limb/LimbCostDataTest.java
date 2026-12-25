package com.grahambartley.shared.gore.limb;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.registry.DynamicRegistryManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LimbCostDataTest {

  @Test
  @DisplayName("with no cost data loaded the built-in table is used")
  void fallsBack() {
    assertEquals(LimbCosts.DEFAULT, LimbCostData.costs(DynamicRegistryManager.EMPTY));
  }
}
