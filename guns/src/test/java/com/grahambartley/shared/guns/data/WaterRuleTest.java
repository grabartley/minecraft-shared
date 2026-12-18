package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class WaterRuleTest {

  @Test
  @DisplayName("data files name each value with its own key")
  void keys() {
    assertEquals(
        List.of("none", "lose_round", "jam"),
        Arrays.stream(WaterRule.values()).map(WaterRule::asString).toList());
  }

  @ParameterizedTest
  @EnumSource(WaterRule.class)
  @DisplayName("every value reads back from its key")
  void roundTrip(final WaterRule value) {
    assertEquals(
        value,
        WaterRule.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(value.asString())).getOrThrow());
  }

  @Test
  @DisplayName("an unknown key is an error")
  void unknown() {
    assertTrue(
        WaterRule.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("sideways")).error().isPresent());
  }
}
