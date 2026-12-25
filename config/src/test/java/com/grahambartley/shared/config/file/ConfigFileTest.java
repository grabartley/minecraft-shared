package com.grahambartley.shared.config.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.api.LegacyReader;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.spec.DeclaredSpec.LegacyFile;
import com.grahambartley.shared.config.value.SettingValues;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigFileTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-03-04T05:06:07Z"), ZoneOffset.UTC);

  @TempDir Path dir;

  private final TestSpecs specs = new TestSpecs();

  private ConfigFile file() {
    return file(Optional.empty(), List.of());
  }

  private ConfigFile file(final Optional<LegacyReader> reader, final List<LegacyFile> legacy) {
    return new ConfigFile(
        dir.resolve("test_mod/server-config.json"),
        specs.spec.worldSections(),
        2,
        reader,
        legacy,
        dir,
        CLOCK);
  }

  private void write(final String json) throws IOException {
    final Path path = dir.resolve("test_mod/server-config.json");
    Files.createDirectories(path.getParent());
    Files.writeString(path, json, StandardCharsets.UTF_8);
  }

  private JsonObject saved() throws IOException {
    return JsonParser.parseString(
            Files.readString(dir.resolve("test_mod/server-config.json"), StandardCharsets.UTF_8))
        .getAsJsonObject();
  }

  private SettingValues defaults() {
    return SettingValues.defaults(specs.spec.worldSettings());
  }

  @Test
  @DisplayName("a missing file loads defaults and asks to be written")
  void missing() {
    final ConfigFile.LoadResult result = file().load();
    assertEquals(defaults(), result.values());
    assertTrue(result.needsWrite());
    assertFalse(result.locked());
  }

  @Test
  @DisplayName("a file that does not parse is kept aside with a timestamp and defaults load")
  void broken() throws IOException {
    write("{ not json");
    final ConfigFile.LoadResult result = file().load();
    assertEquals(defaults(), result.values());
    assertTrue(result.needsWrite());
    assertTrue(
        Files.exists(dir.resolve("test_mod/server-config.broken.2026-03-04T05-06-07Z.json")));
    assertEquals(1, result.warnings().size());
  }

  @Test
  @DisplayName("a second broken file on the same second gets its own name")
  void brokenTwice() throws IOException {
    write("{");
    file().load();
    write("[");
    file().load();
    assertTrue(
        Files.exists(dir.resolve("test_mod/server-config.broken.2026-03-04T05-06-07Z-1.json")));
  }

  @Test
  @DisplayName("a root that is not an object loads defaults the same way")
  void notAnObject() throws IOException {
    write("[1, 2]");
    final ConfigFile.LoadResult result = file().load();
    assertEquals(defaults(), result.values());
    assertTrue(result.warnings().getFirst().contains("is not a JSON object"));
  }

  @Test
  @DisplayName("a wrong type loads that key's default with a warning naming the key")
  void wrongType() throws IOException {
    write("{\"schemaVersion\": 2, \"general\": {\"enabled\": \"false\", \"delay\": 80}}");
    final ConfigFile.LoadResult result = file().load();
    assertEquals(true, result.values().get(specs.enabled));
    assertEquals(80, result.values().get(specs.delay));
    assertTrue(result.warnings().stream().anyMatch(w -> w.contains("general.enabled")));
    assertTrue(result.needsWrite());
  }

  @ParameterizedTest
  @ValueSource(strings = {"1e2147483649", "1e-2147483648"})
  @DisplayName("a number too extreme to read loads that key's default and keeps the other values")
  void unreadableNumber(final String number) throws IOException {
    write("{\"schemaVersion\": 2, \"general\": {\"enabled\": false, \"delay\": " + number + "}}");
    final ConfigFile.LoadResult result = file().load();
    assertEquals(defaults().with(specs.enabled, false), result.values());
    assertEquals(1, result.warnings().size());
    assertTrue(result.warnings().getFirst().contains("'general.delay' has the wrong type"));
    assertTrue(result.needsWrite());
    assertFalse(result.locked());
  }

  @ParameterizedTest
  @ValueSource(strings = {"1e2147483649", "1e-2147483648"})
  @DisplayName("a schema version too extreme to read counts as missing and the values load")
  void unreadableSchema(final String version) throws IOException {
    write("{\"schemaVersion\": " + version + ", \"general\": {\"delay\": 80}}");
    final ConfigFile.LoadResult result = file().load();
    assertEquals(defaults().with(specs.delay, 80), result.values());
    assertTrue(result.warnings().isEmpty());
    assertTrue(result.needsWrite());
    assertFalse(result.locked());
  }

  @Test
  @DisplayName("an out of range number is clamped on load and logged")
  void outOfRange() throws IOException {
    write("{\"schemaVersion\": 2, \"general\": {\"delay\": 9000}}");
    final ConfigFile.LoadResult result = file().load();
    assertEquals(600, result.values().get(specs.delay));
    assertTrue(result.warnings().stream().anyMatch(w -> w.contains("brought to 600")));
  }

  @Test
  @DisplayName("a newer schema loads defaults, is locked and is never rewritten")
  void newerSchema() throws IOException {
    write("{\"schemaVersion\": 3, \"general\": {\"delay\": 80}}");
    final ConfigFile.LoadResult result = file().load();
    assertEquals(defaults(), result.values());
    assertTrue(result.locked());
    assertFalse(result.needsWrite());
  }

  @Test
  @DisplayName("a schema version too big for an int still counts as newer")
  void hugeSchema() throws IOException {
    write("{\"schemaVersion\": 1e40}");
    assertTrue(file().load().locked());
  }

  @Test
  @DisplayName("a moved setting reads its old key only when the new key is missing")
  void moved() throws IOException {
    final Path path = dir.resolve("moved.json");
    final DeclaredSetting<Integer> radius =
        DeclaredSetting.integer("radius", 16, 1, 64).moved("old", "range");
    final DeclaredSpec spec = DeclaredSpec.builder("m").section("area", radius).build();
    final ConfigFile moved =
        new ConfigFile(path, spec.worldSections(), 1, Optional.empty(), List.of(), dir, CLOCK);
    Files.writeString(path, "{\"schemaVersion\": 1, \"old\": {\"range\": 30}}");
    final ConfigFile.LoadResult fromOld = moved.load();
    assertEquals(30, fromOld.values().get(radius));
    assertTrue(fromOld.needsWrite());
    assertTrue(fromOld.warnings().isEmpty());
    moved.save(fromOld.values());
    final JsonObject saved = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    assertFalse(saved.has("old"));
    Files.writeString(
        path, "{\"schemaVersion\": 1, \"old\": {\"range\": 30}, \"area\": {\"radius\": 20}}");
    assertEquals(20, moved.load().values().get(radius));
  }

  @Test
  @DisplayName("unknown keys are logged once, dropped on save and trigger a rewrite")
  void unknownKeys() throws IOException {
    write("{\"schemaVersion\": 2, \"general\": {\"delay\": 80, \"extra\": 1}, \"gone\": {}}");
    final ConfigFile.LoadResult result = file().load();
    assertEquals(
        2, result.warnings().stream().filter(w -> w.startsWith("Dropped unknown key")).count());
    assertTrue(result.needsWrite());
    file().save(result.values());
    assertFalse(saved().has("gone"));
    assertFalse(saved().getAsJsonObject("general").has("extra"));
  }

  @Test
  @DisplayName("a clean current file loads as it is and needs no write")
  void clean() throws IOException {
    file().save(defaults().with(specs.delay, 120));
    final ConfigFile.LoadResult result = file().load();
    assertEquals(120, result.values().get(specs.delay));
    assertFalse(result.needsWrite());
    assertTrue(result.warnings().isEmpty());
  }

  @Test
  @DisplayName("save writes the schema version first and leaves no temp file behind")
  void atomicSave() throws IOException {
    file().save(defaults());
    final String text = Files.readString(dir.resolve("test_mod/server-config.json"));
    assertTrue(text.startsWith("{\n  \"schemaVersion\": 2"));
    try (Stream<Path> files = Files.list(dir.resolve("test_mod"))) {
      assertEquals(
          List.of("server-config.json"), files.map(p -> p.getFileName().toString()).toList());
    }
    assertEquals(40, saved().getAsJsonObject("general").get("delay").getAsInt());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"delayTicks\": 99}",
        "{\"schemaVersion\": 1e2147483649, \"delayTicks\": 99}",
        "{\"schemaVersion\": 1e-2147483648, \"delayTicks\": 99}"
      })
  @DisplayName("a file with no readable schema version runs through the legacy reader")
  void legacyReader(final String json) throws IOException {
    write(json);
    final LegacyReader reader =
        old -> {
          final JsonObject general = new JsonObject();
          general.add("delay", old.get("delayTicks"));
          final JsonObject root = new JsonObject();
          root.add("general", general);
          return Optional.of(root);
        };
    final ConfigFile.LoadResult result = file(Optional.of(reader), List.of()).load();
    assertEquals(99, result.values().get(specs.delay));
    assertTrue(result.needsWrite());
  }

  @Test
  @DisplayName("with no file, the first readable legacy file is read")
  void legacyFiles() throws IOException {
    Files.writeString(dir.resolve("broken-old.json"), "{");
    Files.writeString(dir.resolve("old.json"), "{\"general\": {\"delay\": 77}}");
    final ConfigFile.LoadResult result =
        file(
                Optional.empty(),
                List.of(
                    new LegacyFile("absent.json", Optional::of),
                    new LegacyFile("broken-old.json", Optional::of),
                    new LegacyFile("old.json", Optional::of)))
            .load();
    assertEquals(77, result.values().get(specs.delay));
    assertTrue(result.needsWrite());
    assertTrue(result.warnings().stream().anyMatch(w -> w.contains("broken-old.json")));
  }

  @Test
  @DisplayName("a legacy file that breaks a rule is repaired too")
  void repairsLegacyFiles() throws IOException {
    final DeclaredSetting<Integer> min = DeclaredSetting.integer("min", 1, 0, 10);
    final DeclaredSetting<Integer> max = DeclaredSetting.integer("max", 9, 0, 10);
    min.rule(
        values -> values.get(min) <= values.get(max),
        "reason.order",
        values -> values.with(min, values.get(max)));
    final DeclaredSpec spec = DeclaredSpec.builder("m").section("size", min, max).build();
    Files.writeString(dir.resolve("old.json"), "{\"size\": {\"min\": 8, \"max\": 5}}");
    final ConfigFile.LoadResult result =
        new ConfigFile(
                dir.resolve(spec.worldFile()),
                spec.worldSections(),
                1,
                Optional.empty(),
                List.of(new LegacyFile("old.json", Optional::of)),
                dir,
                CLOCK)
            .load();
    assertEquals(5, result.values().get(min));
    assertTrue(result.warnings().stream().anyMatch(w -> w.contains("'size.min' was 8")));
  }

  @Test
  @DisplayName(
      "an older schema version runs through the legacy reader and the current one does not")
  void legacyReaderByVersion() throws IOException {
    final LegacyReader reader =
        old -> {
          final JsonObject general = new JsonObject();
          general.addProperty("delay", 55);
          final JsonObject root = new JsonObject();
          root.add("general", general);
          return Optional.of(root);
        };
    write("{\"schemaVersion\": 1, \"general\": {\"delay\": 3}}");
    final ConfigFile.LoadResult older = file(Optional.of(reader), List.of()).load();
    assertEquals(55, older.values().get(specs.delay));
    assertTrue(older.needsWrite());

    write("{\"schemaVersion\": 2, \"general\": {\"delay\": 3}}");
    assertEquals(3, file(Optional.of(reader), List.of()).load().values().get(specs.delay));
  }

  @Test
  @DisplayName("settings save at their JSON paths, top level and nested, and load back clean")
  void nestedPaths() throws IOException {
    final DeclaredSetting<Boolean> top = DeclaredSetting.bool("enabled", true);
    final DeclaredSetting<Integer> deep = DeclaredSetting.integer("delayTicks", 10, 1, 99);
    final DeclaredSpec spec =
        DeclaredSpec.builder("nested")
            .add(DeclaredSection.world("main", top).jsonKey(""))
            .add(DeclaredSection.world("gunpowder", deep).jsonKey("explosive.gunpowder"))
            .build();
    final Path path = dir.resolve("nested.json");
    final ConfigFile nested =
        new ConfigFile(path, spec.worldSections(), 1, Optional.empty(), List.of(), dir, CLOCK);

    nested.save(SettingValues.defaults(spec.worldSettings()).with(deep, 20));

    assertEquals(
        JsonParser.parseString(
            "{\"schemaVersion\": 1, \"enabled\": true,"
                + " \"explosive\": {\"gunpowder\": {\"delayTicks\": 20}}}"),
        JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)));
    final ConfigFile.LoadResult loaded = nested.load();
    assertEquals(20, loaded.values().get(deep));
    assertFalse(loaded.needsWrite());
    assertTrue(loaded.warnings().isEmpty());
  }

  @Test
  @DisplayName("settings with dotted keys save as nested objects and load back with every value")
  void dottedKeys() throws IOException {
    final DeclaredSetting<Integer> gold = DeclaredSetting.integer("pickDuration.gold", 40, 1, 999);
    final DeclaredSetting<Integer> iron = DeclaredSetting.integer("pickDuration.iron", 100, 1, 999);
    final DeclaredSetting<Integer> share = DeclaredSetting.integer("share.1", 100, 10, 100);
    final ConfigFile dotted = dotted(gold, iron, share);

    dotted.save(
        SettingValues.defaults(List.of(gold, iron, share))
            .with(gold, 41)
            .with(iron, 101)
            .with(share, 99));

    assertEquals(
        JsonParser.parseString(
            "{\"schemaVersion\": 1, \"locks\":"
                + " {\"pickDuration\": {\"gold\": 41, \"iron\": 101}, \"share\": {\"1\": 99}}}"),
        JsonParser.parseString(
            Files.readString(dir.resolve("dotted.json"), StandardCharsets.UTF_8)));
    final ConfigFile.LoadResult loaded = dotted.load();
    assertEquals(41, loaded.values().get(gold));
    assertEquals(101, loaded.values().get(iron));
    assertEquals(99, loaded.values().get(share));
    assertFalse(loaded.needsWrite());
    assertTrue(loaded.warnings().isEmpty());
  }

  @Test
  @DisplayName("a setting moved from a dotted key loads its old value beside one that stayed")
  void movedDottedKey() throws IOException {
    final DeclaredSetting<Integer> gold =
        DeclaredSetting.integer("gold", 40, 1, 999).moved("locks", "pickDuration.gold");
    final DeclaredSetting<Integer> iron = DeclaredSetting.integer("pickDuration.iron", 100, 1, 999);
    Files.writeString(
        dir.resolve("dotted.json"),
        "{\"schemaVersion\": 1, \"locks\": {\"pickDuration\": {\"gold\": 41, \"iron\": 101}}}");
    final ConfigFile.LoadResult loaded = dotted(gold, iron).load();
    assertEquals(41, loaded.values().get(gold));
    assertEquals(101, loaded.values().get(iron));
    assertTrue(loaded.needsWrite());
  }

  private ConfigFile dotted(final DeclaredSetting<?>... settings) {
    final DeclaredSpec spec = DeclaredSpec.builder("dotted").section("locks", settings).build();
    return new ConfigFile(
        dir.resolve("dotted.json"),
        spec.worldSections(),
        1,
        Optional.empty(),
        List.of(),
        dir,
        CLOCK);
  }
}
