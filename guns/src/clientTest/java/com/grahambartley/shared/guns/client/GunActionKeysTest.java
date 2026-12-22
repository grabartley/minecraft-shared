package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.api.GunKeyNames;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Language;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunActionKeysTest {

  @ParameterizedTest
  @ValueSource(strings = {"en_us", "de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn"})
  @DisplayName("every language names the inspect and bash keys")
  void everyLanguage(final String language) {
    final Map<String, String> keys = new HashMap<>();
    final String path = "/assets/" + Guns.MOD_ID + "/lang/" + language + ".json";
    try (InputStream stream = GunActionKeysTest.class.getResourceAsStream(path)) {
      assertNotNull(stream, "Missing " + path);
      Language.load(stream, keys::put);
    } catch (final IOException error) {
      throw new UncheckedIOException(error);
    }
    assertTrue(keys.containsKey(GunKeyNames.INSPECT));
    assertTrue(keys.containsKey(GunKeyNames.BASH));
  }
}
