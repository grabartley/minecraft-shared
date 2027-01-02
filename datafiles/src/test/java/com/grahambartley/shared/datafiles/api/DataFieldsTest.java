package com.grahambartley.shared.datafiles.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DataFieldsTest {

  private record Lamp(int light, Optional<Integer> range, int oil) {
    private static final Codec<Lamp> CODEC =
        RecordCodecBuilder.create(
            instance ->
                instance
                    .group(
                        DataFields.required("light", Codec.intRange(0, 15)).forGetter(Lamp::light),
                        DataFields.optional("range", Codec.INT).forGetter(Lamp::range),
                        DataFields.optional("oil", Codec.INT, 3).forGetter(Lamp::oil))
                    .apply(instance, Lamp::new));
  }

  private static final Codec<Lamp> ROOM = DataFields.required("lamp", Lamp.CODEC).codec();

  private static DataResult<Lamp> read(final String json) {
    return ROOM.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
  }

  @Test
  @DisplayName("fields are read, and one left out takes its default")
  void reads() {
    assertEquals(
        new Lamp(7, Optional.of(4), 9),
        read("{\"lamp\":{\"light\":7,\"range\":4,\"oil\":9}}").getOrThrow());
    assertEquals(new Lamp(7, Optional.empty(), 3), read("{\"lamp\":{\"light\":7}}").getOrThrow());
  }

  @Test
  @DisplayName("what is written reads back the same")
  void writes() {
    final Lamp lamp = new Lamp(7, Optional.of(4), 9);
    assertEquals(
        lamp,
        ROOM.encodeStart(JsonOps.INSTANCE, lamp)
            .flatMap(json -> ROOM.parse(JsonOps.INSTANCE, json))
            .getOrThrow());
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "{}                                 | lamp: this field is missing",
        "{\"lamp\":{}}                      | lamp: light: this field is missing",
        "{\"lamp\":{\"light\":\"x\"}}       | lamp: light: Not a number",
        "{\"lamp\":{\"light\":16}}          | lamp: light: Value 16 outside of range [0:15]",
        "{\"lamp\":{\"light\":1,\"range\":\"x\"}} | lamp: range: Not a number",
        "{\"lamp\":{\"light\":1,\"oil\":\"x\"}}   | lamp: oil: Not a number"
      })
  void mistakesNameTheField(final String json, final String error) {
    final String message = read(json).error().orElseThrow().message();
    assertTrue(message.startsWith(error), message);
  }
}
