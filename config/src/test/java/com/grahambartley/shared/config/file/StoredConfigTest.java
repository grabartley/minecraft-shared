package com.grahambartley.shared.config.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestSpecs;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StoredConfigTest {

  @TempDir Path dir;

  private final TestSpecs specs = new TestSpecs();

  private ConfigFile file() {
    return new ConfigFile(
        dir.resolve("config.json"),
        specs.spec.worldSections(),
        1,
        Optional.empty(),
        List.of(),
        dir,
        Clock.systemUTC());
  }

  @Test
  @DisplayName("loading a missing file writes the defaults")
  void writesDefaults() {
    final StoredConfig stored = StoredConfig.load(file());
    assertTrue(Files.exists(dir.resolve("config.json")));
    assertEquals(40, stored.values().get(specs.delay));
    assertFalse(stored.locked());
  }

  @Test
  @DisplayName("a commit saves and becomes the current values")
  void commits() throws IOException {
    final StoredConfig stored = StoredConfig.load(file());
    stored.commit(stored.values().with(specs.delay, 90));
    assertEquals(90, stored.values().get(specs.delay));
    assertEquals(90, StoredConfig.load(file()).values().get(specs.delay));
  }

  @Test
  @DisplayName("a file from a newer version is never overwritten")
  void locked() throws IOException {
    final String newer = "{\"schemaVersion\": 5, \"general\": {\"delay\": 3}}";
    Files.writeString(dir.resolve("config.json"), newer);
    final StoredConfig stored = StoredConfig.load(file());
    assertTrue(stored.locked());
    assertThrows(IOException.class, () -> stored.commit(stored.values()));
    assertEquals(newer, Files.readString(dir.resolve("config.json")));
  }
}
