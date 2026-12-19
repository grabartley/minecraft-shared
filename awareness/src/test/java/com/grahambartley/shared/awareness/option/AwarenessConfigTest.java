package com.grahambartley.shared.awareness.option;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.file.ConfigFile;
import com.grahambartley.shared.config.value.ConfigValues;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AwarenessConfigTest {

  @TempDir Path dir;

  @Test
  void savesBothDisplaysOnAsTopLevelKeysOfTheClientFile() throws IOException {
    final Path path = dir.resolve("client.json");
    final ConfigFile file =
        new ConfigFile(
            path,
            AwarenessConfig.SPEC.clientSections(),
            AwarenessConfig.SPEC.schemaVersion(),
            Optional.empty(),
            List.of(),
            dir,
            Clock.systemUTC());

    file.save(ConfigValues.defaults(AwarenessConfig.SPEC.clientSettings()));

    assertEquals(
        JsonParser.parseString(
            "{\"schemaVersion\": 1, \"awarenessMarkers\": true, \"awarenessWedges\": true}"),
        JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)));
  }

  @Test
  void keepsItsFileInTheSharedModFolder() {
    assertEquals("grahambartley_awareness/client.json", AwarenessConfig.SPEC.clientFile());
  }

  @Test
  void hasNoWorldSettings() {
    assertTrue(AwarenessConfig.SPEC.worldSettings().isEmpty());
  }

  @Test
  void isChangedWithTheAwarenessClientCommand() {
    assertEquals("awareness", AwarenessConfig.SPEC.clientCommandRoot());
  }
}
