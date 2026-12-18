package com.grahambartley.shared.guns.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.LegacySettings;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GunSettingsStoreTest {

  private static final Identifier PISTOL = Identifier.of("test", "pistol");
  private static final GunData DATA =
      new GunData(Map.of(PISTOL, TestGuns.wheellock()), Map.of(), Map.of());
  private static final LegacySettings LEGACY =
      new LegacySettings(
          "old-mod.json",
          "guns",
          Map.of("pistolDamage", List.of(LegacySettings.Target.of(PISTOL, GunStat.DAMAGE))));

  @TempDir Path world;

  @AfterEach
  void clear() {
    GunDefinitions.overrides(GunOverrides.NONE);
  }

  @Test
  @DisplayName("opening a world reads its settings before the server starts")
  void openReads() {
    final GunOverrides saved = GunOverrides.NONE.with(PISTOL, GunStat.DAMAGE, 7.0);
    GunSettingsStore.write(GunSettingsStore.file(world), saved);
    GunSettingsStore.open(world);
    assertEquals(saved, GunDefinitions.overrides());
  }

  @Test
  @DisplayName("opening a world with no settings file drops the last world's overrides")
  void openWithoutFile() {
    GunDefinitions.overrides(GunOverrides.NONE.with(PISTOL, GunStat.DAMAGE, 7.0));
    GunSettingsStore.open(world);
    assertEquals(GunOverrides.NONE, GunDefinitions.overrides());
    assertFalse(Files.exists(GunSettingsStore.file(world)));
  }

  @Test
  @DisplayName("the settings file lives in the module's own folder in the world")
  void file() {
    assertEquals(
        world.resolve("grahambartley_guns").resolve("gun-settings.json"),
        GunSettingsStore.file(world));
  }

  @Test
  @DisplayName("a world with no settings file starts one with no overrides")
  void fresh() {
    assertEquals(GunOverrides.NONE, GunSettingsStore.load(world, DATA, List.of(LEGACY)));
    assertTrue(Files.exists(GunSettingsStore.file(world)));
  }

  @Test
  @DisplayName("old settings move into the new file once, and the new file wins after that")
  void movesLegacyOnce() throws IOException {
    Files.writeString(world.resolve("old-mod.json"), "{\"guns\": {\"pistolDamage\": 12}}");
    final GunOverrides moved = GunSettingsStore.load(world, DATA, List.of(LEGACY));
    assertEquals(GunOverrides.NONE.with(PISTOL, GunStat.DAMAGE, 12), moved);
    Files.writeString(world.resolve("old-mod.json"), "{\"guns\": {\"pistolDamage\": 20}}");
    assertEquals(moved, GunSettingsStore.load(world, DATA, List.of(LEGACY)));
  }

  @Test
  @DisplayName("an old settings file that is broken moves nothing")
  void brokenLegacy() throws IOException {
    Files.writeString(world.resolve("old-mod.json"), "{not json");
    assertEquals(GunOverrides.NONE, GunSettingsStore.load(world, DATA, List.of(LEGACY)));
  }

  @Test
  @DisplayName("written overrides read back the same")
  void writeAndRead() {
    final GunOverrides overrides = GunOverrides.NONE.with(PISTOL, GunStat.SPEED, 8);
    GunSettingsStore.write(GunSettingsStore.file(world), overrides);
    assertEquals(Optional.of(overrides), GunSettingsStore.read(GunSettingsStore.file(world)));
    assertEquals(overrides, GunSettingsStore.load(world, DATA, List.of()));
  }

  @Test
  @DisplayName("a broken settings file is kept as it is and no overrides are used")
  void brokenFile() throws IOException {
    final Path file = GunSettingsStore.file(world);
    Files.createDirectories(file.getParent());
    Files.writeString(file, "{\"test:pistol\": {\"bayonet\": 1}}", StandardCharsets.UTF_8);
    assertEquals(GunOverrides.NONE, GunSettingsStore.load(world, DATA, List.of(LEGACY)));
    assertEquals(
        "{\"test:pistol\": {\"bayonet\": 1}}", Files.readString(file, StandardCharsets.UTF_8));
  }
}
