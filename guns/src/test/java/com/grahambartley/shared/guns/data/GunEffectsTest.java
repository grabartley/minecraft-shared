package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GunEffectsTest {

  private static DataResult<GunEffects> parse(final String json) {
    return GunEffects.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
  }

  @Test
  @DisplayName("an effect with no fields uses the defaults")
  void defaults() {
    assertEquals(
        new GunEffects(
            false,
            Optional.of(new GunEffects.Tracer(40, 0xFFB347)),
            Optional.of(new GunEffects.Light(12, 16, 20)),
            Optional.of(new GunEffects.Laser(64, 16, 0xFF2020)),
            Optional.of(new GunEffects.Outline(16)),
            Optional.empty()),
        parse("{\"tracer\": {}, \"light\": {}, \"laser\": {}, \"outline\": {}}").getOrThrow());
    assertEquals(GunEffects.NONE, parse("{}").getOrThrow());
  }

  @Test
  @DisplayName("every field is read")
  void reads() {
    final String json =
        """
        {
          "non_lethal": true,
          "tracer": {"ticks": 10, "color": "#00FF00"},
          "light": {"level": 7, "range": 24, "cone": 35},
          "laser": {"range": 32, "seen_from": 8, "color": "blue"},
          "outline": {"range": 12},
          "muzzle_smoke": "wisp"
        }
        """;
    assertEquals(
        new GunEffects(
            true,
            Optional.of(new GunEffects.Tracer(10, 0x00FF00)),
            Optional.of(new GunEffects.Light(7, 24, 35)),
            Optional.of(new GunEffects.Laser(32, 8, 0x5555FF)),
            Optional.of(new GunEffects.Outline(12)),
            Optional.of(MuzzleSmoke.WISP)),
        parse(json).getOrThrow());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"tracer\": {\"ticks\": 0}}",
        "{\"tracer\": {\"color\": \"no such colour\"}}",
        "{\"light\": {\"level\": 16}}",
        "{\"light\": {\"range\": 65}}",
        "{\"light\": {\"cone\": 91}}",
        "{\"laser\": {\"range\": 0}}",
        "{\"laser\": {\"seen_from\": -1}}",
        "{\"outline\": {\"range\": 129}}",
        "{\"muzzle_smoke\": \"cloud\"}"
      })
  @DisplayName("a value outside its limits is refused")
  void refuses(final String json) {
    assertTrue(parse(json).error().isPresent());
  }

  @Test
  @DisplayName("a later effect replaces an earlier one of its kind and leaves the others")
  void then() {
    final GunEffects round =
        parse("{\"tracer\": {\"ticks\": 10}, \"laser\": {\"range\": 8}}").getOrThrow();
    final GunEffects mod = parse("{\"laser\": {\"range\": 32}, \"light\": {}}").getOrThrow();
    final GunEffects both = round.then(mod);
    assertEquals(round.tracer(), both.tracer());
    assertEquals(mod.laser(), both.laser());
    assertEquals(mod.light(), both.light());
    assertEquals(Optional.empty(), both.outline());
  }

  @Test
  @DisplayName("a mod can choose the muzzle smoke, and one that says nothing keeps the gun's")
  void smoke() {
    final GunEffects wisp = parse("{\"muzzle_smoke\": \"wisp\"}").getOrThrow();
    final GunEffects puff = parse("{\"muzzle_smoke\": \"puff\"}").getOrThrow();
    assertEquals(Optional.of(MuzzleSmoke.PUFF), wisp.then(puff).muzzleSmoke());
    assertEquals(Optional.of(MuzzleSmoke.WISP), wisp.then(GunEffects.NONE).muzzleSmoke());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  @DisplayName("one non-lethal part makes the whole gun non-lethal")
  void nonLethal(final boolean first) {
    final GunEffects rubber = parse("{\"non_lethal\": true}").getOrThrow();
    assertTrue((first ? rubber.then(GunEffects.NONE) : GunEffects.NONE.then(rubber)).nonLethal());
  }
}
