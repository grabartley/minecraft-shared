package com.grahambartley.shared.guns.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.api.ConfigFiles;
import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.guns.Guns;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Language;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GunsConfigTest {

  @TempDir Path dir;

  private static Map<String, String> lang(final String language) {
    final Map<String, String> keys = new HashMap<>();
    final String path = "/assets/" + Guns.MOD_ID + "/lang/" + language + ".json";
    try (InputStream stream = GunsConfigTest.class.getResourceAsStream(path)) {
      assertNotNull(stream, "Missing " + path);
      Language.load(stream, keys::put);
    } catch (final IOException error) {
      throw new UncheckedIOException(error);
    }
    return keys;
  }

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

  @Test
  @DisplayName("the client file sits in the module's own folder")
  void files() {
    assertEquals("gb_guns/client.json", GunsConfig.SPEC.clientFile());
  }

  @Test
  @DisplayName("the client command is /gunsclient, apart from the operators' /guns command")
  void command() {
    assertEquals("gunsclient", GunsConfig.SPEC.clientCommandRoot());
  }

  @ParameterizedTest
  @ValueSource(strings = {"en_us", "de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn"})
  @DisplayName("every language names the option and its section")
  void everyLanguage(final String language) {
    assertEquals(List.of(), GunsConfig.SPEC.missingLangKeys(lang(language).keySet()));
  }
}
