package com.grahambartley.shared.config.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigFilesTest {

  private final Setting<Integer> delay = Setting.integer("delay", 40, 1, 600).moved("old", "wait");
  private final Setting<Boolean> particles = Setting.bool("particles", true);
  private final ConfigSpec spec =
      ConfigSpec.builder("files_test")
          .section("general", delay)
          .add(ConfigSection.client("visuals", particles).jsonKey(""))
          .build();

  private final Setting<Integer> min = Setting.integer("min", 1, 0, 10);
  private final Setting<Integer> max =
      Setting.integer("max", 9, 0, 10)
          .rule(
              values -> values.get(this.min) <= values.get(this.max),
              "reason.order",
              values -> values.with(this.min, values.get(this.max)));

  @TempDir Path dir;

  @Test
  @DisplayName("an old world file loads its values and is saved in the current layout")
  void loadsAnOldWorldFile() throws IOException {
    final Path file = dir.resolve("files_test/server-config.json");
    Files.createDirectories(file.getParent());
    Files.writeString(file, "{\"schemaVersion\": 1, \"old\": {\"wait\": 90}}");

    assertEquals(90, ConfigFiles.loadWorld(spec, dir).get(delay));
    assertEquals(
        JsonParser.parseString("{\"schemaVersion\": 1, \"general\": {\"delay\": 90}}"),
        JsonParser.parseString(Files.readString(file)));
  }

  @ParameterizedTest(name = "client file: {0}")
  @ValueSource(booleans = {false, true})
  @DisplayName("a file that breaks a rule loads repaired and is saved with the values in use")
  void repairsAndSaves(final boolean client) throws IOException {
    final ConfigSpec sizes =
        ConfigSpec.builder("sizes_test")
            .add(
                client
                    ? ConfigSection.client("size", min, max)
                    : ConfigSection.world("size", min, max))
            .build();
    final Path file = dir.resolve(client ? sizes.clientFile() : sizes.worldFile());
    Files.createDirectories(file.getParent());
    Files.writeString(file, "{\"schemaVersion\": 1, \"size\": {\"min\": 8, \"max\": 5}}");

    final ConfigValues loaded =
        client ? ConfigFiles.loadClient(sizes, dir) : ConfigFiles.loadWorld(sizes, dir);
    assertEquals(5, loaded.get(min));
    assertEquals(5, loaded.get(max));
    assertEquals(
        JsonParser.parseString("{\"schemaVersion\": 1, \"size\": {\"min\": 5, \"max\": 5}}"),
        JsonParser.parseString(Files.readString(file)));
  }

  @Test
  @DisplayName("a missing client file is written with the defaults")
  void writesAMissingClientFile() throws IOException {
    assertEquals(true, ConfigFiles.loadClient(spec, dir).get(particles));
    assertEquals(
        JsonParser.parseString("{\"schemaVersion\": 1, \"particles\": true}"),
        JsonParser.parseString(Files.readString(dir.resolve(spec.clientFile()))));
  }
}
