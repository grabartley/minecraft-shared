package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ImpactKindTest {

  @ParameterizedTest
  @CsvSource({
    "stone, STONE",
    "wood, WOOD",
    "metal, METAL",
    "ricochet, RICOCHET",
    "glass, GLASS",
    "dirt, DIRT",
    "water, WATER"
  })
  @DisplayName("each kind of impact is named by its own key")
  void keys(final String key, final ImpactKind kind) {
    assertEquals(
        kind, ImpactKind.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(key)).getOrThrow());
  }
}
