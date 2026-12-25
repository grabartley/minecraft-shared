package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.api.ConfigFiles;
import com.grahambartley.shared.config.api.ConfigValues;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GunsConfigTest {

  @TempDir Path dir;

  @Test
  @DisplayName("aiming is held by default and saved at the top of the client file")
  void savesAimToggleOff() throws IOException {
    final ConfigValues values = ConfigFiles.loadClient(GunsConfig.SPEC, dir);

    assertFalse(values.get(GunsConfig.AIM_TOGGLE));
    assertEquals(
        JsonParser.parseString(
            "{\"schemaVersion\": 1, \"aimToggle\": false, \"cameraShake\": 100}"),
        JsonParser.parseString(
            Files.readString(dir.resolve("gb_guns/client.json"), StandardCharsets.UTF_8)));
  }
}
