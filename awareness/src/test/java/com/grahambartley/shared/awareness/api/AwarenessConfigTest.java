package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.api.ConfigFiles;
import com.grahambartley.shared.config.api.WorldSettings;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AwarenessConfigTest {

  @TempDir Path dir;

  @Test
  void savesBothDisplaysOnAsTopLevelKeysOfTheClientFile() throws IOException {
    ConfigFiles.loadClient(AwarenessConfig.SPEC, dir);

    assertEquals(
        JsonParser.parseString(
            "{\"schemaVersion\": 1, \"awarenessMarkers\": true, \"awarenessWedges\": true}"),
        JsonParser.parseString(
            Files.readString(dir.resolve("gb_awareness/client.json"), StandardCharsets.UTF_8)));
  }

  @Test
  void hasNoWorldSettings() {
    assertThrows(
        IllegalArgumentException.class, () -> WorldSettings.value(AwarenessConfig.MARKERS));
    assertThrows(IllegalArgumentException.class, () -> WorldSettings.value(AwarenessConfig.WEDGES));
  }

  @Test
  void isChangedWithTheAwarenessClientCommand() {
    assertEquals("awareness", AwarenessConfig.SPEC.clientCommandRoot());
  }
}
