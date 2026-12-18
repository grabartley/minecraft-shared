package com.grahambartley.shared.gore.limb;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.registry.DynamicRegistryManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LimbCostDataTest {

  private static final Path COSTS =
      Path.of("src/main/resources/data/grahambartley_gore/grahambartley_gore/limb_costs");

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"humanoid"})
  @DisplayName("the shipped cost table loads and matches the built-in fallback")
  void shippedMatchesFallback(final String id) throws IOException {
    assertEquals(id, LimbCostData.HUMANOID.getPath());
    assertEquals(
        LimbCosts.DEFAULT,
        LimbCosts.CODEC
            .parse(
                JsonOps.INSTANCE,
                JsonParser.parseString(Files.readString(COSTS.resolve(id + ".json"))))
            .getOrThrow());
  }

  @Test
  @DisplayName("with no cost data loaded the built-in table is used")
  void fallsBack() {
    assertEquals(LimbCosts.DEFAULT, LimbCostData.costs(DynamicRegistryManager.EMPTY));
  }
}
