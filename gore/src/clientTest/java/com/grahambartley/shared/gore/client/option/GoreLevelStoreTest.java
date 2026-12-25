package com.grahambartley.shared.gore.client.option;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.migration.Adoptions.LegacyClientLevel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GoreLevelStoreTest {

  private static final List<String> CHANGES = new ArrayList<>();

  @TempDir Path config;

  @BeforeAll
  static void listen() {
    GoreClientEvents.LEVEL_CHANGED.register(
        (before, after) -> CHANGES.add(before.id() + ">" + after.id()));
  }

  @BeforeEach
  void forget() {
    CHANGES.clear();
  }

  @Test
  @DisplayName("a level set is used at once and kept for the next start")
  void setKeeps() throws IOException {
    GoreLevelStore.load(config);
    assertEquals(GoreLevel.FULL, GoreLevelStore.level());
    GoreLevelStore.set(GoreLevel.OFF);
    assertEquals(GoreLevel.OFF, GoreLevelStore.level());
    assertEquals(GoreLevel.OFF, GoreLevelStore.load(config, List.of()));
    GoreLevelStore.set(GoreLevel.REDUCED);
    GoreLevelStore.load(config);
    assertEquals(GoreLevel.REDUCED, GoreLevelStore.level());
  }

  @Test
  @DisplayName("a new level is announced once with the level before it, and the same level is not")
  void announcesChanges() {
    GoreLevelStore.load(config);
    GoreLevelStore.set(GoreLevel.REDUCED);
    GoreLevelStore.set(GoreLevel.REDUCED);
    GoreLevelStore.set(GoreLevel.OFF);
    assertEquals(List.of("full>reduced", "reduced>off"), CHANGES);
  }

  private static final List<LegacyClientLevel> OLD =
      List.of(
          new LegacyClientLevel("first_mod/client-state.json", "gore"),
          new LegacyClientLevel("second_mod.json", "blood"));

  private void put(final String file, final String text) throws IOException {
    final Path path = config.resolve(file);
    Files.createDirectories(path.getParent());
    Files.writeString(path, text, StandardCharsets.UTF_8);
  }

  private String stored() throws IOException {
    return JsonParser.parseString(
            Files.readString(GoreLevelStore.file(config), StandardCharsets.UTF_8))
        .getAsJsonObject()
        .get("gore")
        .getAsString();
  }

  @Test
  @DisplayName("the option lives in the module's own folder of the config directory")
  void file() {
    assertEquals(config.resolve("gb_gore").resolve("client.json"), GoreLevelStore.file(config));
  }

  @Test
  @DisplayName("with no file anywhere gore is Full and the module writes its own file")
  void fresh() throws IOException {
    assertEquals(GoreLevel.FULL, GoreLevelStore.load(config, OLD));
    assertEquals("full", stored());
  }

  @Test
  @DisplayName("a mod's old setting is read once and kept in the module's file")
  void adopts() throws IOException {
    put("first_mod/client-state.json", "{\"gore\": \"reduced\", \"other\": 3}");
    assertEquals(GoreLevel.REDUCED, GoreLevelStore.load(config, OLD));
    assertEquals("reduced", stored());
    put("first_mod/client-state.json", "{\"gore\": \"off\"}");
    assertEquals(GoreLevel.REDUCED, GoreLevelStore.load(config, OLD));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"{\"gore\": \"gruesome\"}", "{\"gore\": 2}", "{}", "not json"})
  @DisplayName("an old setting that cannot be read is skipped for the next mod's")
  void skipsUnreadable(final String text) throws IOException {
    put("first_mod/client-state.json", text);
    put("second_mod.json", "{\"blood\": \"off\"}");
    assertEquals(GoreLevel.OFF, GoreLevelStore.load(config, OLD));
  }

  @Test
  @DisplayName("the module's own file wins over any old setting")
  void ownFileWins() throws IOException {
    put("first_mod/client-state.json", "{\"gore\": \"off\"}");
    GoreLevelStore.write(GoreLevelStore.file(config), GoreLevel.REDUCED);
    assertEquals(GoreLevel.REDUCED, GoreLevelStore.load(config, OLD));
  }

  @Test
  @DisplayName("a broken file is kept as it is and gore is drawn at Full")
  void brokenFileKept() throws IOException {
    put("gb_gore/client.json", "{\"gore\": ");
    assertEquals(GoreLevel.FULL, GoreLevelStore.load(config, OLD));
    assertEquals(
        "{\"gore\": ", Files.readString(GoreLevelStore.file(config), StandardCharsets.UTF_8));
  }
}
