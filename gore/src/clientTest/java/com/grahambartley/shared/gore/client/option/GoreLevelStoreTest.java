package com.grahambartley.shared.gore.client.option;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mockStatic;

import com.grahambartley.shared.config.api.ConfigFiles;
import com.grahambartley.shared.config.client.api.ClientSettings;
import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.GoreConfig;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.migration.Adoptions;
import com.grahambartley.shared.gore.migration.Adoptions.LegacyClientLevel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

class GoreLevelStoreTest {

  private static final List<LegacyClientLevel> OLD =
      List.of(
          new LegacyClientLevel("first_mod/client-state.json", "gore"),
          new LegacyClientLevel("second_mod.json", "blood"));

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

  @AfterEach
  void full() {
    GoreLevelStore.changed(GoreLevel.FULL);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(GoreLevel.class)
  @DisplayName("loading uses the saved level without announcing it")
  void loads(final GoreLevel saved) {
    try (MockedStatic<ClientSettings> settings = mockStatic(ClientSettings.class)) {
      settings.when(() -> ClientSettings.value(GoreConfig.LEVEL)).thenReturn(saved);
      GoreLevelStore.load(config);
    }
    assertEquals(saved, GoreLevelStore.level());
    assertEquals(List.of(), CHANGES);
  }

  @Test
  @DisplayName("a level that cannot be saved is reported and still used, and can be set back")
  void setsUnsaved() {
    final Optional<Text> refusal = Optional.of(Text.literal("no"));
    try (MockedStatic<ClientSettings> settings = mockStatic(ClientSettings.class)) {
      settings.when(() -> ClientSettings.set(GoreConfig.LEVEL, GoreLevel.OFF)).thenReturn(refusal);
      settings
          .when(() -> ClientSettings.set(GoreConfig.LEVEL, GoreLevel.FULL))
          .thenReturn(Optional.empty());
      assertEquals(refusal, GoreLevelStore.set(GoreLevel.OFF));
      assertEquals(GoreLevel.OFF, GoreLevelStore.level());
      assertEquals(Optional.empty(), GoreLevelStore.set(GoreLevel.FULL));
    }
    assertEquals(GoreLevel.FULL, GoreLevelStore.level());
    assertEquals(List.of("full>off", "off>full"), CHANGES);
  }

  @Test
  @DisplayName("loading uses a mod's old level even when the module's file cannot be written")
  void loadsUnwritten() throws IOException {
    Adoptions.addClientLevel(new LegacyClientLevel("load_test/client.json", "gore"));
    put("load_test/client.json", "{\"gore\": \"reduced\"}");
    Files.writeString(config.resolve("gb_gore"), "a file where the folder goes");
    try (MockedStatic<ClientSettings> settings = mockStatic(ClientSettings.class)) {
      settings.when(() -> ClientSettings.value(GoreConfig.LEVEL)).thenReturn(GoreLevel.FULL);
      GoreLevelStore.load(config);
    }
    assertEquals(GoreLevel.REDUCED, GoreLevelStore.level());
  }

  @Test
  @DisplayName("a new level is announced once with the level before it, and the same level is not")
  void announcesChanges() {
    GoreLevelStore.changed(GoreLevel.REDUCED);
    GoreLevelStore.changed(GoreLevel.REDUCED);
    GoreLevelStore.changed(GoreLevel.OFF);
    assertEquals(GoreLevel.OFF, GoreLevelStore.level());
    assertEquals(List.of("full>reduced", "reduced>off"), CHANGES);
  }

  private void put(final String file, final String text) throws IOException {
    final Path path = config.resolve(file);
    Files.createDirectories(path.getParent());
    Files.writeString(path, text, StandardCharsets.UTF_8);
  }

  private GoreLevel adopted() {
    GoreLevelStore.adopt(config, OLD);
    return ConfigFiles.loadClient(GoreConfig.SPEC, config).get(GoreConfig.LEVEL);
  }

  @Test
  @DisplayName("with no old setting anywhere gore is Full")
  void fresh() {
    assertEquals(GoreLevel.FULL, adopted());
  }

  @Test
  @DisplayName("a mod's old setting is read once and kept in the module's file")
  void adopts() throws IOException {
    put("first_mod/client-state.json", "{\"gore\": \"reduced\", \"other\": 3}");
    assertEquals(GoreLevel.REDUCED, adopted());
    put("first_mod/client-state.json", "{\"gore\": \"off\"}");
    assertEquals(GoreLevel.REDUCED, adopted());
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"{\"gore\": \"gruesome\"}", "{\"gore\": 2}", "{}", "not json"})
  @DisplayName("an old setting that cannot be read is skipped for the next mod's")
  void skipsUnreadable(final String text) throws IOException {
    put("first_mod/client-state.json", text);
    put("second_mod.json", "{\"blood\": \"off\"}");
    assertEquals(GoreLevel.OFF, adopted());
  }

  @Test
  @DisplayName("the module's own file wins over any old setting")
  void ownFileWins() throws IOException {
    put("first_mod/client-state.json", "{\"gore\": \"off\"}");
    put("gb_gore/client.json", "{\"gore\": \"reduced\"}");
    assertEquals(GoreLevel.REDUCED, adopted());
  }
}
