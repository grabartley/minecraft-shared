package com.grahambartley.shared.gore.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.api.ConfigFiles;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GoreConfigTest {

  @TempDir Path dir;

  @Test
  @DisplayName("gore is Full by default and saved at the top of the client file")
  void savesFull() throws IOException {
    assertEquals(
        GoreLevel.FULL, ConfigFiles.loadClient(GoreConfig.SPEC, dir).get(GoreConfig.LEVEL));
    assertEquals(
        JsonParser.parseString("{\"schemaVersion\": 1, \"gore\": \"full\"}"),
        JsonParser.parseString(
            Files.readString(dir.resolve("gb_gore/client.json"), StandardCharsets.UTF_8)));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(GoreLevel.class)
  @DisplayName("a file that holds only the level loads it")
  void loadsLevelAlone(final GoreLevel level) throws IOException {
    final Path file = dir.resolve("gb_gore/client.json");
    Files.createDirectories(file.getParent());
    Files.writeString(file, "{\"gore\": \"" + level.id() + "\"}", StandardCharsets.UTF_8);
    assertEquals(level, ConfigFiles.loadClient(GoreConfig.SPEC, dir).get(GoreConfig.LEVEL));
  }
}
