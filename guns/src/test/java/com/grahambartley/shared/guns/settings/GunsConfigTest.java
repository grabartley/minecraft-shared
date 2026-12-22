package com.grahambartley.shared.guns.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.file.ConfigFile;
import com.grahambartley.shared.config.spec.ConfigLangCheck;
import com.grahambartley.shared.config.value.ConfigValues;
import com.grahambartley.shared.guns.Guns;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    final Path path = dir.resolve("client.json");
    final ConfigFile file =
        new ConfigFile(
            path,
            GunsConfig.SPEC.clientSections(),
            GunsConfig.SPEC.schemaVersion(),
            Optional.empty(),
            List.of(),
            dir,
            Clock.systemUTC());

    file.save(ConfigValues.defaults(GunsConfig.SPEC.clientSettings()));

    assertEquals(
        JsonParser.parseString("{\"schemaVersion\": 1, \"aimToggle\": false}"),
        JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)));
  }

  @Test
  @DisplayName("the client file sits in the module's own folder, with no world settings")
  void files() {
    assertEquals("gb_guns/client.json", GunsConfig.SPEC.clientFile());
    assertTrue(GunsConfig.SPEC.worldSettings().isEmpty());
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
    assertEquals(List.of(), ConfigLangCheck.missing(GunsConfig.SPEC, lang(language).keySet()));
  }
}
