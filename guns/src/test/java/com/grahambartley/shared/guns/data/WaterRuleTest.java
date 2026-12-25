package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WaterRuleTest {

  @ParameterizedTest
  @CsvSource({"none, NONE", "lose_round, LOSE_ROUND", "jam, JAM"})
  @DisplayName("each value reads from its own key in data")
  void keys(final String key, final WaterRule value) {
    assertEquals(
        value, WaterRule.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(key)).getOrThrow());
  }
}
