package com.grahambartley.shared.datafiles.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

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

  @Test
  @DisplayName("each of several mistakes has its whole path")
  void everyMistakeHasItsPath() {
    final String message =
        read("{\"lamp\":{\"light\":99,\"range\":\"x\"}}").error().orElseThrow().message();
    assertTrue(message.contains("lamp: light: Value 99 outside of range [0:15]"), message);
    assertTrue(message.contains("lamp: range: Not a number"), message);
    assertFalse(message.contains("lamp: lamp:"), message);
  }

  @Test
  @DisplayName("a rule about a whole object names the object, after a wrong first choice inside it")
  void ruleAboutAnObject() {
    final Codec<Integer> light =
        Codec.withAlternative(
                DataFields.required("light", Codec.INT).codec(),
                DataFields.required("glow", Codec.INT).codec())
            .validate(value -> DataResult.error(() -> value + " is no light"));
    assertEquals(
        "lamp: 4 is no light",
        DataFields.required("lamp", light)
            .codec()
            .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"lamp\":{\"glow\":4}}"))
            .error()
            .orElseThrow()
            .message());
  }

  static Stream<Arguments> mixedMistakes() {
    final Codec<List<Lamp>> lamps = Lamp.CODEC.listOf();
    final Codec<List<Integer>> two =
        DataFields.required("lights", Codec.intRange(0, 15).listOf())
            .codec()
            .validate(
                lights ->
                    lights.size() == 2
                        ? DataResult.success(lights)
                        : DataResult.error(() -> "needs two lights", lights));
    return Stream.of(
        Arguments.of(
            lamps,
            "[{\"light\":99},7]",
            List.of("lamp: light: Value 99 outside of range [0:15]", "lamp: Not a JSON object: 7")),
        Arguments.of(
            lamps,
            "[7,{\"light\":99}]",
            List.of("lamp: light: Value 99 outside of range [0:15]", "lamp: Not a JSON object: 7")),
        Arguments.of(
            two,
            "{\"lights\":[99]}",
            List.of("lamp: lights: Value 99 outside of range [0:15]", "lamp: needs two lights")),
        Arguments.of(
            Codec.either(Codec.INT, Lamp.CODEC),
            "{\"light\":99}",
            List.of(
                "lamp: Failed to parse either", "lamp: light: Value 99 outside of range [0:15]")));
  }

  @ParameterizedTest(name = "{1}")
  @MethodSource("mixedMistakes")
  @DisplayName("a mistake of the object itself has its path beside one of a field in it")
  void mixedMistakesHaveTheirPaths(
      final Codec<?> codec, final String json, final List<String> errors) {
    final String message =
        DataFields.required("lamp", codec)
            .codec()
            .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"lamp\":" + json + "}"))
            .error()
            .orElseThrow()
            .message();
    assertTrue(message.startsWith("lamp: "), message);
    errors.forEach(error -> assertTrue(message.contains(error), message));
    assertFalse(message.contains("lamp: lamp:"), message);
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
