package com.grahambartley.shared.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.util.Language;

public final class TestLanguage {

  private static boolean installed;

  private TestLanguage() {}

  public static synchronized void install() {
    if (installed) {
      return;
    }
    final Language vanilla = Language.getInstance();
    final Map<String, String> keys = load(Config.MOD_ID, "en_us");
    Language.setInstance(
        new Language() {
          @Override
          public String get(final String key, final String fallback) {
            final String own = keys.get(key);
            return own != null ? own : vanilla.get(key, fallback);
          }

          @Override
          public boolean hasTranslation(final String key) {
            return keys.containsKey(key) || vanilla.hasTranslation(key);
          }

          @Override
          public boolean isRightToLeft() {
            return false;
          }

          @Override
          public OrderedText reorder(final StringVisitable text) {
            return vanilla.reorder(text);
          }
        });
    installed = true;
  }

  private static Map<String, String> load(final String namespace, final String language) {
    final String path = "/assets/" + namespace + "/lang/" + language + ".json";
    final Map<String, String> keys = new HashMap<>();
    try (InputStream stream = TestLanguage.class.getResourceAsStream(path)) {
      if (stream == null) {
        throw new IllegalStateException("Missing " + path);
      }
      Language.load(stream, keys::put);
    } catch (IOException error) {
      throw new UncheckedIOException(error);
    }
    return keys;
  }
}
