package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StepActionTest {

  @ParameterizedTest
  @CsvSource({
    "none, NONE",
    "spend_charge, SPEND_CHARGE",
    "seat_round, SEAT_ROUND",
    "swap_magazine, SWAP_MAGAZINE",
    "chamber, CHAMBER",
    "insert_round, INSERT_ROUND"
  })
  @DisplayName("each value reads from its own key in data")
  void keys(final String key, final StepAction value) {
    assertEquals(
        value, StepAction.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(key)).getOrThrow());
  }
}
