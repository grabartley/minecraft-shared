package com.grahambartley.shared.gore.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GoreSettingsStoreTest {

  private static final LegacySettings LEGACY =
      LegacySettings.of(
          "old-mod.json", "dismemberment", Map.of("humanBleedSeconds", "bleedSeconds"));

  @TempDir Path world;

  @AfterEach
  void clear() {
    GoreSettingsStore.reset();
  }

  @Test
  @DisplayName("the settings file lives in the module's own folder in the world")
  void file() {
    assertEquals(
        world.resolve("grahambartley_gore").resolve("gore-settings.json"),
        GoreSettingsStore.file(world));
  }

  @Test
  @DisplayName("opening a world reads its settings before the server starts")
  void openReads() {
    final GoreSettings saved = GoreSettings.DEFAULT.with(GoreSetting.SEVER_CHANCE, 70);
    GoreSettingsStore.write(GoreSettingsStore.file(world), saved);
    GoreSettingsStore.open(world);
    assertEquals(saved, GoreSettingsStore.current());
  }

  @Test
  @DisplayName(
      "opening a world with no settings file drops the last world's settings and writes nothing")
  void openWithoutFile() {
    final Path other = world.resolve("other");
    GoreSettingsStore.write(
        GoreSettingsStore.file(other), GoreSettings.DEFAULT.with(GoreSetting.ENABLED, 0));
    GoreSettingsStore.open(other);
    GoreSettingsStore.open(world);
    assertEquals(GoreSettings.DEFAULT, GoreSettingsStore.current());
    assertFalse(Files.exists(GoreSettingsStore.file(world)));
  }

  @Test
  @DisplayName("a world with no settings file starts one with the defaults")
  void fresh() {
    assertEquals(GoreSettings.DEFAULT, GoreSettingsStore.load(world, List.of(LEGACY)));
    assertEquals(
        Optional.of(GoreSettings.DEFAULT), GoreSettingsStore.read(GoreSettingsStore.file(world)));
  }

  @Test
  @DisplayName("old settings move into the new file once, and the new file wins after that")
  void movesLegacyOnce() throws IOException {
    Files.writeString(
        world.resolve("old-mod.json"), "{\"dismemberment\": {\"humanBleedSeconds\": 90}}");
    final GoreSettings moved = GoreSettingsStore.load(world, List.of(LEGACY));
    assertEquals(GoreSettings.DEFAULT.with(GoreSetting.BLEED_SECONDS, 90), moved);
    Files.writeString(
        world.resolve("old-mod.json"), "{\"dismemberment\": {\"humanBleedSeconds\": 10}}");
    assertEquals(moved, GoreSettingsStore.load(world, List.of(LEGACY)));
  }

  @Test
  @DisplayName("an old settings file that is broken moves nothing")
  void brokenLegacy() throws IOException {
    Files.writeString(world.resolve("old-mod.json"), "{not json");
    assertEquals(GoreSettings.DEFAULT, GoreSettingsStore.load(world, List.of(LEGACY)));
  }

  @Test
  @DisplayName("a broken settings file is kept as it is and the defaults are used")
  void brokenFile() throws IOException {
    final Path file = GoreSettingsStore.file(world);
    Files.createDirectories(file.getParent());
    Files.writeString(file, "{\"severChance\": \"often\"}", StandardCharsets.UTF_8);
    assertEquals(GoreSettings.DEFAULT, GoreSettingsStore.load(world, List.of(LEGACY)));
    assertEquals("{\"severChance\": \"often\"}", Files.readString(file, StandardCharsets.UTF_8));
    assertTrue(GoreSettingsStore.read(file).isEmpty());
  }

  @Test
  @DisplayName("a value out of bounds in the file is clamped on load")
  void clampedOnLoad() throws IOException {
    final Path file = GoreSettingsStore.file(world);
    Files.createDirectories(file.getParent());
    Files.writeString(file, "{\"bleedSeconds\": 5000}", StandardCharsets.UTF_8);
    assertEquals(600, GoreSettingsStore.load(world, List.of()).bleedSeconds());
  }

  @Test
  @DisplayName("resetting goes back to the defaults")
  void reset() {
    GoreSettingsStore.write(
        GoreSettingsStore.file(world), GoreSettings.DEFAULT.with(GoreSetting.ENABLED, 0));
    GoreSettingsStore.open(world);
    GoreSettingsStore.reset();
    assertEquals(GoreSettings.DEFAULT, GoreSettingsStore.current());
  }
}
