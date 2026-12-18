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
  @DisplayName("duplicate sections, keys or JSON keys and an empty spec are refused")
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
                .add(ConfigSection.world("b").jsonKey("a"))
                .build());
    assertThrows(IllegalArgumentException.class, () -> ConfigSpec.builder("m").build());
    assertThrows(IllegalArgumentException.class, () -> ConfigSpec.builder("Bad Id"));
    assertThrows(IllegalArgumentException.class, () -> ConfigSpec.builder("m").schemaVersion(0));
  }
}
