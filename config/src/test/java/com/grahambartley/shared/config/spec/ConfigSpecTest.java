package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.config.TestSpecs;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConfigSpecTest {

  @Test
  @DisplayName("defaults give the standard file paths, command roots and lang prefix")
  void defaults() {
    final ConfigSpec spec = new TestSpecs().spec;
    assertEquals("test_mod/server-config.json", spec.worldFile());
    assertEquals("test_mod/client.json", spec.clientFile());
    assertEquals("test_mod", spec.commandRoot());
    assertEquals("test_modclient", spec.clientCommandRoot());
    assertEquals("config.test_mod.title", spec.titleKey());
    assertEquals(ConfigSpec.DEFAULT_SCHEMA_VERSION, spec.schemaVersion());
  }

  @Test
  @DisplayName("client sections come first, then world sections in the order declared")
  void order() {
    final TestSpecs specs = new TestSpecs();
    assertEquals(
        List.of("visuals", "general", "world"),
        specs.spec.sections().stream().map(ConfigSection::id).toList());
    assertEquals(List.of(specs.particles, specs.volume), specs.spec.clientSettings());
    assertEquals(9, specs.spec.worldSettings().size());
    assertEquals(Optional.of(specs.radius), specs.spec.setting("world.radius"));
  }

  @Test
  @DisplayName("a mod can override every path, root and prefix")
  void overrides() {
    final ConfigSpec spec =
        ConfigSpec.builder("dogs")
            .section("a", Setting.bool("x", true))
            .worldFile("dogs.json")
            .clientFile("dogs-client.json")
            .commandRoot("dogsunleashed", "du")
            .clientCommandRoot("duc")
            .langPrefix("dogs.config")
            .schemaVersion(3)
            .build();
    assertEquals("dogs.json", spec.worldFile());
    assertEquals("dogs-client.json", spec.clientFile());
    assertEquals("dogsunleashed", spec.commandRoot());
    assertEquals(List.of("du"), spec.commandAliases());
    assertEquals("duc", spec.clientCommandRoot());
    assertEquals("dogs.config.a.x", spec.setting("a.x").orElseThrow().langStem());
    assertEquals(3, spec.schemaVersion());
  }

  @Test
  @DisplayName("duplicate sections, keys or JSON paths and an empty spec are refused")
  void refusesClashes() {
    assertThrows(
        IllegalArgumentException.class,
        () -> ConfigSpec.builder("m").section("a", Setting.bool("x", true)).section("a").build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            ConfigSpec.builder("m")
                .section("a", Setting.bool("x", true), Setting.bool("y", true).jsonKey("x"))
                .build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            ConfigSpec.builder("m")
                .section("a", Setting.bool("x", true))
                .add(ConfigSection.world("b", Setting.bool("x", true)).jsonKey("a"))
                .build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            ConfigSpec.builder("m")
                .section("a", Setting.bool("b", true))
                .add(ConfigSection.world("c", Setting.bool("x", true)).jsonKey("a.b"))
                .build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            ConfigSpec.builder("m")
                .add(
                    ConfigSection.world("a", Setting.integer("schemaVersion", 1, 0, 9)).jsonKey(""))
                .build());
    assertThrows(IllegalArgumentException.class, () -> ConfigSpec.builder("m").build());
    assertThrows(IllegalArgumentException.class, () -> ConfigSpec.builder("Bad Id"));
    assertThrows(IllegalArgumentException.class, () -> ConfigSpec.builder("m").schemaVersion(0));
  }

  @Test
  @DisplayName("sections can share a JSON key, nest deeper or sit at the top of the file")
  void jsonPaths() {
    final Setting<Boolean> top = Setting.bool("top", true);
    final Setting<Boolean> shared = Setting.bool("shared", true);
    final Setting<Integer> deep = Setting.integer("delayTicks", 10, 1, 99);
    ConfigSpec.builder("m")
        .add(ConfigSection.world("a", top).jsonKey(""))
        .add(ConfigSection.world("b", shared).jsonKey(""))
        .add(ConfigSection.world("c", deep).jsonKey("explosive.gunpowder"))
        .build();

    assertEquals("top", top.jsonPath().toString());
    assertEquals("shared", shared.jsonPath().toString());
    assertEquals("explosive.gunpowder.delayTicks", deep.jsonPath().toString());
  }

  @Test
  @DisplayName("a JSON key with an empty part or spaces is refused")
  void badJsonKeys() {
    assertThrows(IllegalArgumentException.class, () -> ConfigSection.world("a").jsonKey("a..b"));
    assertThrows(IllegalArgumentException.class, () -> ConfigSection.world("a").jsonKey(".a"));
    assertThrows(IllegalArgumentException.class, () -> ConfigSection.world("a").jsonKey("a b"));
    assertThrows(IllegalArgumentException.class, () -> Setting.bool("x", true).jsonKey("a.b"));
    assertThrows(IllegalArgumentException.class, () -> Setting.bool("x", true).jsonKey(""));
    assertThrows(IllegalArgumentException.class, () -> Setting.bool("x", true).moved("a..b", "x"));
  }

  @Test
  @DisplayName("an old place a setting moved from must not overlap a live or another old place")
  void movedPaths() {
    assertOverlap(
        "JSON paths 'a.x' and 'a.x' overlap in one file",
        ConfigSpec.builder("m")
            .section("a", Setting.bool("x", true), Setting.bool("y", true).moved("a", "x")));
    assertOverlap(
        "JSON paths 'old.flag' and 'old.flag' overlap in one file",
        ConfigSpec.builder("m")
            .section("a", Setting.bool("x", true).moved("old", "flag"))
            .section("b", Setting.bool("y", true).moved("old", "flag")));
    assertOverlap(
        "JSON paths 'a.x' and 'a.x.y' overlap in one file",
        ConfigSpec.builder("m")
            .section("a", Setting.bool("x", true))
            .section("b", Setting.bool("y", true).moved("a.x", "y")));

    final Setting<Boolean> moved = Setting.bool("y", true).moved("old", "flag");
    ConfigSpec.builder("m")
        .section("a", Setting.bool("x", true), moved)
        .add(ConfigSection.client("c", Setting.bool("flag", true)).jsonKey("old"))
        .build();
    assertEquals("old.flag", moved.movedFrom().orElseThrow().path().toString());
  }

  private static void assertOverlap(final String message, final ConfigSpec.Builder builder) {
    assertEquals(
        message, assertThrows(IllegalArgumentException.class, builder::build).getMessage());
  }
}
