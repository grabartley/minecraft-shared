package com.grahambartley.shared.gore.limb;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LimbLossTest {

  @ParameterizedTest(name = "{0} is {1}")
  @CsvSource({
    "ONE_LEG, one_leg",
    "MAIN_ARM, main_arm",
    "OFF_ARM, off_arm",
    "BOTH_ARMS, both_arms",
    "REPLACED_LEG, replaced_leg",
    "REPLACED_ARM, replaced_arm"
  })
  @DisplayName("each loss reads from the name the cost table keys it by")
  void named(final LimbLoss loss, final String name) {
    assertEquals(name, loss.asString());
    assertEquals(
        loss, LimbLoss.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(name)).getOrThrow());
  }
}
