package com.grahambartley.shared.guns.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunOverrides;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GunSettingsStoreTest {

  private static final Identifier PISTOL = Identifier.of("test", "pistol");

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
  @DisplayName("a world with no settings file starts one with no overrides")
  void createsFile() {
    GunSettingsStore.create(world);
    assertTrue(Files.exists(GunSettingsStore.file(world)));
    assertEquals(GunOverrides.NONE, GunSettingsStore.load(world));
  }

  @Test
  @DisplayName("a world that has a settings file keeps it")
  void keepsFile() {
    final GunOverrides saved = GunOverrides.NONE.with(PISTOL, GunStat.DAMAGE, 7.0);
    GunSettingsStore.write(GunSettingsStore.file(world), saved);
    GunSettingsStore.create(world);
    assertEquals(saved, GunSettingsStore.load(world));
  }

  @Test
  @DisplayName("written overrides read back the same")
  void writeAndRead() {
    final GunOverrides overrides = GunOverrides.NONE.with(PISTOL, GunStat.SPEED, 8);
    GunSettingsStore.write(GunSettingsStore.file(world), overrides);
    assertEquals(Optional.of(overrides), GunSettingsStore.read(GunSettingsStore.file(world)));
    assertEquals(overrides, GunSettingsStore.load(world));
  }

  @Test
  @DisplayName("a broken settings file is kept as it is and no overrides are used")
  void brokenFile() throws IOException {
    final Path file = GunSettingsStore.file(world);
    Files.createDirectories(file.getParent());
    Files.writeString(file, "{\"test:pistol\": {\"bayonet\": 1}}", StandardCharsets.UTF_8);
    assertEquals(GunOverrides.NONE, GunSettingsStore.load(world));
    assertEquals(
        "{\"test:pistol\": {\"bayonet\": 1}}", Files.readString(file, StandardCharsets.UTF_8));
  }
}
