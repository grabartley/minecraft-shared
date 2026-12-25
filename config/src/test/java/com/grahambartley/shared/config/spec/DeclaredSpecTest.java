package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.api.CommandLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DeclaredSpecTest {

  @Test
  @DisplayName("defaults give the standard file paths, command roots and lang prefix")
  void defaults() {
    final DeclaredSpec spec = new TestSpecs().spec;
    assertEquals("test_mod/server-config.json", spec.worldFile());
    assertEquals("test_mod/client.json", spec.clientFile());
    assertEquals("test_mod", spec.commandRoot());
    assertEquals("test_modclient", spec.clientCommandRoot());
    assertEquals("config.test_mod.title", spec.titleKey());
    assertEquals(DeclaredSpec.DEFAULT_SCHEMA_VERSION, spec.schemaVersion());
    assertEquals(Optional.empty(), spec.commandGroup());
    assertEquals(CommandLayout.SECTIONS, spec.commandLayout());
    assertEquals(Optional.empty(), spec.clientCommandGroup());
    assertEquals(CommandLayout.SECTIONS, spec.clientCommandLayout());
  }

  @Test
  @DisplayName("client sections come first, then world sections in the order declared")
  void order() {
    final TestSpecs specs = new TestSpecs();
    assertEquals(
        List.of("visuals", "general", "world"),
        specs.spec.sections().stream().map(DeclaredSection::id).toList());
    assertEquals(List.of(specs.particles, specs.volume), specs.spec.clientSettings());
    assertEquals(10, specs.spec.worldSettings().size());
    assertEquals(Optional.of(specs.radius), specs.spec.setting("world.radius"));
  }

  @Test
  @DisplayName("a mod can override every path, root and prefix")
  void overrides() {
    final DeclaredSpec spec =
        DeclaredSpec.builder("dogs")
            .section("a", DeclaredSetting.bool("x", true))
            .worldFile("dogs.json")
            .clientFile("dogs-client.json")
            .commandRoot("dogsunleashed", "du")
            .commandGroup("config")
            .commandLayout(CommandLayout.VERBS)
            .clientCommandRoot("duc")
            .clientCommandGroup("mine")
            .clientCommandLayout(CommandLayout.KEYS)
            .langPrefix("dogs.config")
            .schemaVersion(3)
            .build();
    assertEquals("dogs.json", spec.worldFile());
    assertEquals("dogs-client.json", spec.clientFile());
    assertEquals("dogsunleashed", spec.commandRoot());
    assertEquals(List.of("du"), spec.commandAliases());
    assertEquals(Optional.of("config"), spec.commandGroup());
    assertEquals(CommandLayout.VERBS, spec.commandLayout());
    assertEquals("duc", spec.clientCommandRoot());
    assertEquals(Optional.of("mine"), spec.clientCommandGroup());
    assertEquals(CommandLayout.KEYS, spec.clientCommandLayout());
    assertEquals("dogs.config.a.x", spec.setting("a.x").orElseThrow().langStem());
    assertEquals(3, spec.schemaVersion());
  }

  @Test
  @DisplayName("duplicate sections, keys or JSON paths and an empty spec are refused")
  void refusesClashes() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            DeclaredSpec.builder("m")
                .section("a", DeclaredSetting.bool("x", true))
                .section("a")
                .build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            DeclaredSpec.builder("m")
                .section(
                    "a",
                    DeclaredSetting.bool("x", true),
                    DeclaredSetting.bool("y", true).jsonKey("x"))
                .build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            DeclaredSpec.builder("m")
                .section("a", DeclaredSetting.bool("x", true))
                .add(DeclaredSection.world("b", DeclaredSetting.bool("x", true)).jsonKey("a"))
                .build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            DeclaredSpec.builder("m")
                .section("a", DeclaredSetting.bool("b", true))
                .add(DeclaredSection.world("c", DeclaredSetting.bool("x", true)).jsonKey("a.b"))
                .build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            DeclaredSpec.builder("m")
                .section("a", DeclaredSetting.bool("b", true), DeclaredSetting.bool("b.c", true))
                .build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            DeclaredSpec.builder("m")
                .add(
                    DeclaredSection.world("a", DeclaredSetting.integer("schemaVersion", 1, 0, 9))
                        .jsonKey(""))
                .build());
    assertThrows(IllegalArgumentException.class, () -> DeclaredSpec.builder("m").build());
    assertThrows(IllegalArgumentException.class, () -> DeclaredSpec.builder("Bad Id"));
    assertThrows(IllegalArgumentException.class, () -> DeclaredSpec.builder("m").schemaVersion(0));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "config admin", "Config", "1st"})
  @DisplayName("a command group nobody could type is refused")
  void refusesABadCommandGroup(final String name) {
    final DeclaredSpec.Builder builder = DeclaredSpec.builder("m");
    assertThrows(IllegalArgumentException.class, () -> builder.commandGroup(name));
    assertThrows(IllegalArgumentException.class, () -> builder.clientCommandGroup(name));
  }

  @Test
  @DisplayName("a missing command layout is refused")
  void refusesNoCommandLayout() {
    final DeclaredSpec.Builder builder = DeclaredSpec.builder("m");
    assertThrows(NullPointerException.class, () -> builder.commandLayout(null));
    assertThrows(NullPointerException.class, () -> builder.clientCommandLayout(null));
  }

  @Test
  @DisplayName("sections can share a JSON key, nest deeper or sit at the top of the file")
  void jsonPaths() {
    final DeclaredSetting<Boolean> top = DeclaredSetting.bool("top", true);
    final DeclaredSetting<Boolean> shared = DeclaredSetting.bool("shared", true);
    final DeclaredSetting<Integer> deep = DeclaredSetting.integer("delayTicks", 10, 1, 99);
    DeclaredSpec.builder("m")
        .add(DeclaredSection.world("a", top).jsonKey(""))
        .add(DeclaredSection.world("b", shared).jsonKey(""))
        .add(DeclaredSection.world("c", deep).jsonKey("explosive.gunpowder"))
        .build();

    assertEquals("top", top.jsonPath().toString());
    assertEquals("shared", shared.jsonPath().toString());
    assertEquals("explosive.gunpowder.delayTicks", deep.jsonPath().toString());
  }

  @Test
  @DisplayName("a JSON key with an empty part or spaces is refused")
  void badJsonKeys() {
    assertThrows(IllegalArgumentException.class, () -> DeclaredSection.world("a").jsonKey("a..b"));
    assertThrows(IllegalArgumentException.class, () -> DeclaredSection.world("a").jsonKey(".a"));
    assertThrows(IllegalArgumentException.class, () -> DeclaredSection.world("a").jsonKey("a b"));
    assertThrows(
        IllegalArgumentException.class, () -> DeclaredSetting.bool("x", true).jsonKey("a..b"));
    assertThrows(IllegalArgumentException.class, () -> DeclaredSetting.bool("x", true).jsonKey(""));
    assertThrows(
        IllegalArgumentException.class, () -> DeclaredSetting.bool("x", true).moved("a..b", "x"));
  }

  @Test
  @DisplayName("an old place a setting moved from must not overlap a live or another old place")
  void movedPaths() {
    assertOverlap(
        "JSON paths 'a.x' and 'a.x' overlap in one file",
        DeclaredSpec.builder("m")
            .section(
                "a",
                DeclaredSetting.bool("x", true),
                DeclaredSetting.bool("y", true).moved("a", "x")));
    assertOverlap(
        "JSON paths 'old.flag' and 'old.flag' overlap in one file",
        DeclaredSpec.builder("m")
            .section("a", DeclaredSetting.bool("x", true).moved("old", "flag"))
            .section("b", DeclaredSetting.bool("y", true).moved("old", "flag")));
    assertOverlap(
        "JSON paths 'a.x' and 'a.x.y' overlap in one file",
        DeclaredSpec.builder("m")
            .section("a", DeclaredSetting.bool("x", true))
            .section("b", DeclaredSetting.bool("y", true).moved("a.x", "y")));

    final DeclaredSetting<Boolean> moved = DeclaredSetting.bool("y", true).moved("old", "flag");
    DeclaredSpec.builder("m")
        .section("a", DeclaredSetting.bool("x", true), moved)
        .add(DeclaredSection.client("c", DeclaredSetting.bool("flag", true)).jsonKey("old"))
        .build();
    assertEquals("old.flag", moved.movedFrom().orElseThrow().path().toString());
  }

  @Test
  @DisplayName("every section, setting and option needs a title or label and a description")
  void requiredLangKeys() {
    final List<String> keys = new TestSpecs().spec.missingLangKeys(List.of());
    assertTrue(keys.contains("config.test_mod.title"));
    assertTrue(keys.contains("config.test_mod.general.title"));
    assertTrue(keys.contains("config.test_mod.general.description"));
    assertTrue(keys.contains("config.test_mod.general.delay"));
    assertTrue(keys.contains("config.test_mod.general.delay.description"));
    assertTrue(keys.contains("config.test_mod.general.mode.owner_only"));
    assertTrue(keys.contains("config.test_mod.general.mode.everyone"));
    assertEquals(1 + 3 * 2 + 12 * 2 + 2, keys.size());
  }

  @Test
  @DisplayName("missing keys are listed and present ones are not")
  void missingLangKeys() {
    final TestSpecs specs = new TestSpecs();
    final List<String> present = new ArrayList<>(specs.spec.missingLangKeys(List.of()));
    present.remove("config.test_mod.general.delay.description");
    assertEquals(
        List.of("config.test_mod.general.delay.description"), specs.spec.missingLangKeys(present));
  }

  @Test
  @DisplayName("the verb layout needs every world key to be its own and none to be called all")
  void verbKeys() {
    final Supplier<DeclaredSpec.Builder> sameKey =
        () ->
            DeclaredSpec.builder("m")
                .section("a", DeclaredSetting.bool("x", true))
                .section("b", DeclaredSetting.bool("x", true));
    sameKey.get().build();
    assertThrows(
        IllegalArgumentException.class,
        () -> sameKey.get().commandLayout(CommandLayout.VERBS).build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            DeclaredSpec.builder("m")
                .section("a", DeclaredSetting.bool("all", true))
                .commandLayout(CommandLayout.VERBS)
                .build());
    DeclaredSpec.builder("m")
        .section("a", DeclaredSetting.bool("x", true))
        .clientSection("b", DeclaredSetting.bool("x", true))
        .commandLayout(CommandLayout.VERBS)
        .build();
  }

  @Test
  @DisplayName("command words that start another setting's words are refused in either layout")
  void overlappingCommandWords() {
    assertOverlap(
        "Commands cannot tell setting 'a.mode.gold' from 'a.mode'",
        DeclaredSpec.builder("m")
            .section(
                "a",
                DeclaredSetting.bool("mode", true),
                DeclaredSetting.bool("mode.gold", true).jsonKey("gold")));
    final Supplier<DeclaredSpec.Builder> apart =
        () ->
            DeclaredSpec.builder("m")
                .section("a", DeclaredSetting.bool("mode", true))
                .section("b", DeclaredSetting.bool("mode.gold", true));
    apart.get().build();
    assertOverlap(
        "Commands cannot tell setting 'b.mode.gold' from 'a.mode'",
        apart.get().commandLayout(CommandLayout.VERBS));
    assertOverlap(
        "Commands cannot tell setting 'a.all.x' from 'all'",
        DeclaredSpec.builder("m")
            .section("a", DeclaredSetting.bool("all.x", true))
            .commandLayout(CommandLayout.VERBS));
  }

  @ParameterizedTest
  @ValueSource(strings = {"status", "reset", "help", "reset.all"})
  @DisplayName("the keys layout refuses a key that starts with one of its own words")
  void reservedKeys(final String key) {
    final Supplier<DeclaredSpec.Builder> world =
        () -> DeclaredSpec.builder("m").section("a", DeclaredSetting.bool(key, true));
    final Supplier<DeclaredSpec.Builder> client =
        () -> DeclaredSpec.builder("m").clientSection("a", DeclaredSetting.bool(key, true));
    world.get().clientCommandLayout(CommandLayout.KEYS).build();
    client.get().commandLayout(CommandLayout.KEYS).build();
    final String message =
        "Commands cannot tell setting 'a." + key + "' from '" + key.split("\\.")[0] + "'";
    assertOverlap(message, world.get().commandLayout(CommandLayout.KEYS));
    assertOverlap(message, client.get().clientCommandLayout(CommandLayout.KEYS));
  }

  @Test
  @DisplayName("the keys layout needs each key once in the world tree and once in the client tree")
  void repeatedKeys() {
    final Supplier<DeclaredSpec.Builder> apart =
        () ->
            DeclaredSpec.builder("m")
                .section("a", DeclaredSetting.bool("x", true))
                .clientSection("b", DeclaredSetting.bool("x", true))
                .commandLayout(CommandLayout.KEYS)
                .clientCommandLayout(CommandLayout.KEYS);
    apart.get().build();
    assertThrows(
        IllegalArgumentException.class,
        () -> apart.get().section("c", DeclaredSetting.bool("x", true)).build());
    assertThrows(
        IllegalArgumentException.class,
        () -> apart.get().clientSection("c", DeclaredSetting.bool("x", true)).build());
  }

  @Test
  @DisplayName("a runtime choice needs a line for its default")
  void runtimeChoiceLangKey() {
    final DeclaredSpec spec =
        DeclaredSpec.builder("radio")
            .clientSection("voice", DeclaredSetting.runtimeChoice("microphone"))
            .build();
    assertTrue(spec.missingLangKeys(List.of()).contains("config.radio.voice.microphone.default"));
  }

  private static void assertOverlap(final String message, final DeclaredSpec.Builder builder) {
    assertEquals(
        message, assertThrows(IllegalArgumentException.class, builder::build).getMessage());
  }
}
