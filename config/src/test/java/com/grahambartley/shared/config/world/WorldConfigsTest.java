package com.grahambartley.shared.config.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.TestSpecs;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldConfigsTest {

  @TempDir Path world;

  @AfterEach
  void close() {
    WorldConfigs.close();
  }

  @Test
  @DisplayName("opening a world loads its file, and opening it again reads the file again")
  void reopenReloads() throws IOException {
    final TestSpecs specs = new TestSpecs("world_reopen");
    ConfigRegistry.register(specs.spec);
    WorldConfigs.open(world);
    final Path file = world.resolve("world_reopen/server-config.json");
    assertTrue(Files.exists(file));
    assertEquals(40, WorldConfigs.value(specs.delay));

    Files.writeString(file, "{\"schemaVersion\": 1, \"general\": {\"delay\": 70}}");
    WorldConfigs.open(world);

    assertEquals(70, WorldConfigs.value(specs.delay));
  }

  @Test
  @DisplayName(
      "ensuring the open world is open keeps what it loaded, and opens a world when none is")
  void ensureOpen(@TempDir final Path other) throws IOException {
    final TestSpecs specs = new TestSpecs("world_ensure");
    ConfigRegistry.register(specs.spec);
    WorldConfigs.ensureOpen(world);
    assertEquals(Optional.of(world.toAbsolutePath().normalize()), WorldConfigs.world());
    Files.writeString(
        world.resolve("world_ensure/server-config.json"),
        "{\"schemaVersion\": 1, \"general\": {\"delay\": 70}}");

    WorldConfigs.ensureOpen(world);
    assertEquals(40, WorldConfigs.value(specs.delay));

    Files.createDirectories(other.resolve("world_ensure"));
    Files.writeString(
        other.resolve("world_ensure/server-config.json"),
        "{\"schemaVersion\": 1, \"general\": {\"delay\": 55}}");
    WorldConfigs.ensureOpen(other);
    assertEquals(Optional.of(other.toAbsolutePath().normalize()), WorldConfigs.world());
    assertEquals(55, WorldConfigs.value(specs.delay));
  }

  @Test
  @DisplayName("a spec registered after the world opened loads on first use")
  void lateSpec() {
    WorldConfigs.open(world);
    final TestSpecs specs = new TestSpecs("world_late");
    ConfigRegistry.register(specs.spec);
    assertTrue(WorldConfigs.store(specs.spec).isPresent());
    assertTrue(Files.exists(world.resolve("world_late/server-config.json")));
  }

  @Test
  @DisplayName("with no world open there is no store and values are the defaults")
  void noWorld() {
    final TestSpecs specs = new TestSpecs("world_none");
    ConfigRegistry.register(specs.spec);
    assertEquals(Optional.empty(), WorldConfigs.world());
    assertEquals(Optional.empty(), WorldConfigs.store(specs.spec));
    assertEquals(40, WorldConfigs.value(specs.delay));
  }

  @Test
  @DisplayName("a client setting has no world value")
  void clientSetting() {
    final TestSpecs specs = new TestSpecs("world_client");
    ConfigRegistry.register(specs.spec);
    assertThrows(IllegalArgumentException.class, () -> WorldConfigs.value(specs.particles));
  }
}
