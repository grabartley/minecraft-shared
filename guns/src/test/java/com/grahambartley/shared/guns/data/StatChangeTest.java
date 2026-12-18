package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class StatChangeTest {

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "'{\"set\": 4}', SET, 4",
    "'{\"multiply\": 1.5}', MULTIPLY, 1.5",
    "'{\"add\": -2}', ADD, -2"
  })
  @DisplayName("a change names one operation and its value")
  void reads(final String json, final StatChange.Op op, final double value) {
    final StatChange change =
        StatChange.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    assertEquals(new StatChange(op, value), change);
    assertEquals(
        JsonParser.parseString(json),
        StatChange.CODEC.encodeStart(JsonOps.INSTANCE, change).getOrThrow());
  }

  @ParameterizedTest
  @ValueSource(strings = {"{}", "{\"set\": 1, \"add\": 2}", "{\"divide\": 2}"})
  @DisplayName("a change with no operation, two of them or an unknown one is an error")
  void rejects(final String json) {
    assertTrue(
        StatChange.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).error().isPresent());
  }

  @Test
  @DisplayName("the shorthands build each operation")
  void shorthands() {
    assertEquals(new StatChange(StatChange.Op.SET, 1), StatChange.set(1));
    assertEquals(new StatChange(StatChange.Op.MULTIPLY, 2), StatChange.multiply(2));
    assertEquals(new StatChange(StatChange.Op.ADD, 3), StatChange.add(3));
  }
}
