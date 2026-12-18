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

class FireActionTest {

  @Test
  @DisplayName("data files name each value with its own key")
  void keys() {
    assertEquals(
        List.of("semi", "automatic", "burst", "pump", "bolt"),
        Arrays.stream(FireAction.values()).map(FireAction::asString).toList());
  }

  @ParameterizedTest
  @EnumSource(FireAction.class)
  @DisplayName("every value reads back from its key")
  void roundTrip(final FireAction value) {
    assertEquals(
        value,
        FireAction.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(value.asString())).getOrThrow());
  }

  @Test
  @DisplayName("an unknown key is an error")
  void unknown() {
    assertTrue(
        FireAction.CODEC
            .parse(JsonOps.INSTANCE, new JsonPrimitive("sideways"))
            .error()
            .isPresent());
  }
}
