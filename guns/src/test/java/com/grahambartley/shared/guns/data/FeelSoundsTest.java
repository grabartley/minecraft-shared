package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.rule.HitMark;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class FeelSoundsTest {

  private static FeelSounds parse(final String json) {
    return FeelSounds.CODEC
        .codec()
        .parse(JsonOps.INSTANCE, JsonParser.parseString(json))
        .getOrThrow();
  }

  private static Identifier own(final String path) {
    return Identifier.of("gb_guns", path);
  }

  @Test
  @DisplayName("a gun that names no feel sounds gets the module's own")
  void defaults() {
    assertEquals(FeelSounds.DEFAULTS, parse("{}"));
    assertEquals(own("near_miss"), FeelSounds.DEFAULTS.nearMiss());
    assertEquals(own("casing"), FeelSounds.DEFAULTS.casing());
  }

  @Test
  @DisplayName("each feel sound reads from its own key")
  void keys() {
    assertEquals(
        new FeelSounds(
            Identifier.of("a", "enclosed"),
            Identifier.of("a", "open"),
            Identifier.of("a", "casing"),
            Map.of(ImpactKind.WOOD, Identifier.of("a", "wood")),
            Identifier.of("a", "hit"),
            Identifier.of("a", "headshot"),
            Identifier.of("a", "kill"),
            Identifier.of("a", "near_miss")),
        parse(
            """
            {"enclosed_echo": "a:enclosed", "open_echo": "a:open", "casing": "a:casing",
             "impacts": {"wood": "a:wood"}, "hit": "a:hit", "headshot": "a:headshot",
             "kill": "a:kill", "near_miss": "a:near_miss"}
            """));
  }

  @ParameterizedTest
  @EnumSource(ImpactKind.class)
  @DisplayName("an impact the gun does not name keeps the module's sound")
  void impact(final ImpactKind kind) {
    final FeelSounds sounds = parse("{\"impacts\": {\"wood\": \"a:wood\"}}");
    assertEquals(
        kind == ImpactKind.WOOD ? Identifier.of("a", "wood") : own("impact." + kind.asString()),
        sounds.impact(kind));
  }

  @ParameterizedTest
  @CsvSource({"HIT, hit", "HEADSHOT, headshot", "KILL, kill"})
  @DisplayName("each hit mark has its own sound")
  void mark(final HitMark mark, final String path) {
    assertEquals(own(path), FeelSounds.DEFAULTS.mark(mark));
  }

  @ParameterizedTest
  @CsvSource({"true, echo.enclosed", "false, echo.open"})
  @DisplayName("the echo depends on whether there is a roof")
  void echo(final boolean enclosed, final String path) {
    assertEquals(own(path), FeelSounds.DEFAULTS.echo(enclosed));
  }
}
