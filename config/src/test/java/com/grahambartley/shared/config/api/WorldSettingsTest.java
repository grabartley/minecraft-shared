package com.grahambartley.shared.config.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.config.world.WorldConfigs;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldSettingsTest {

  @TempDir Path world;

  @AfterEach
  void close() {
    WorldConfigs.close();
  }

  @Test
  @DisplayName("a registered spec's settings read the open world's file, and the defaults before")
  void readsTheOpenWorld() throws IOException {
    final Setting<Integer> delay = Setting.integer("delay", 40, 1, 600);
    final ConfigSpec spec =
        ConfigSpec.builder("world_settings_read").section("general", delay).build();
    spec.register();
    assertEquals(40, WorldSettings.value(delay));

    Files.createDirectories(world.resolve("world_settings_read"));
    Files.writeString(
        world.resolve(spec.worldFile()), "{\"schemaVersion\": 1, \"general\": {\"delay\": 70}}");
    WorldConfigs.open(world);

    assertEquals(70, WorldSettings.value(delay));
    assertEquals(70, WorldSettings.values(spec).get(delay));
  }

  @Test
  @DisplayName("a client setting has no world value or world listener")
  void refusesAClientSetting() {
    final Setting<Boolean> particles = Setting.bool("particles", true);
    ConfigSpec.builder("world_settings_client")
        .clientSection("visuals", particles)
        .build()
        .register();
    assertThrows(IllegalArgumentException.class, () -> WorldSettings.value(particles));
    assertThrows(
        IllegalArgumentException.class,
        () -> WorldSettings.onChange(particles, (server, value) -> {}));
  }

  @Test
  @DisplayName("a client setting is refused as one before its spec is registered")
  void refusesAClientSettingOfAnUnregisteredSpec() {
    final Setting<Boolean> sparks = Setting.bool("sparks", true);
    ConfigSpec.builder("world_settings_unregistered").clientSection("visuals", sparks).build();
    assertThrows(IllegalArgumentException.class, () -> WorldSettings.value(sparks));
  }

  @Test
  @DisplayName("a setting outside every registered spec is refused with the reason")
  void refusesAnUnregisteredSetting() {
    final Setting<Boolean> loose = Setting.bool("loose", true);
    assertThrows(IllegalStateException.class, () -> WorldSettings.value(loose));
    assertThrows(
        IllegalStateException.class, () -> WorldSettings.onChange(loose, (server, value) -> {}));
  }
}
