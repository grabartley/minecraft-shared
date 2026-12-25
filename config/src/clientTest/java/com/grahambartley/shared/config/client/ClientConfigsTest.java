package com.grahambartley.shared.config.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

class ClientConfigsTest {

  @TempDir Path config;

  @Test
  @DisplayName("a mod with no client settings gets empty client values without a client file")
  void noClientSettings() {
    final DeclaredSpec spec =
        DeclaredSpec.builder("world_only")
            .section("general", DeclaredSetting.bool("flag", true))
            .build();
    assertEquals(SettingValues.defaults(spec.clientSettings()), ClientConfigs.values(spec));
  }

  @Test
  @DisplayName("reading a world setting from the client settings is refused")
  void worldSetting() {
    final TestSpecs specs = new TestSpecs();
    final IllegalArgumentException refused =
        assertThrows(IllegalArgumentException.class, () -> ClientConfigs.value(specs.radius));
    assertEquals(
        "Setting 'world.radius' is a world setting, not a client setting", refused.getMessage());
  }

  @Test
  @DisplayName("a value set from code is saved, heard and read back, and a bad one is refused")
  void setsFromCode() throws IOException {
    final List<Integer> heard = new ArrayList<>();
    final DeclaredSetting<Integer> size =
        DeclaredSetting.integer("size", 1, 1, 9).onChange(heard::add);
    DeclaredSpec.builder("set_from_code").clientSection("look", size).build().register();
    final FabricLoader loader = mock(FabricLoader.class);
    when(loader.getConfigDir()).thenReturn(config);
    try (MockedStatic<FabricLoader> loaders = mockStatic(FabricLoader.class)) {
      loaders.when(FabricLoader::getInstance).thenReturn(loader);
      assertEquals(Optional.empty(), ClientConfigs.set(size, 4));
      assertTrue(ClientConfigs.set(size, 10).isPresent());
      assertEquals(4, ClientConfigs.value(size));
    }
    assertEquals(List.of(4), heard);
    assertEquals(
        JsonParser.parseString("{\"schemaVersion\": 1, \"look\": {\"size\": 4}}"),
        JsonParser.parseString(
            Files.readString(config.resolve("set_from_code/client.json"), StandardCharsets.UTF_8)));
  }

  @Test
  @DisplayName("setting a world setting from the client settings is refused")
  void setsNoWorldSetting() {
    final TestSpecs specs = new TestSpecs();
    assertThrows(IllegalArgumentException.class, () -> ClientConfigs.set(specs.radius, 20));
  }
}
