package com.grahambartley.shared.skills;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.util.Language;

public final class TestLanguages {

  private TestLanguages() {}

  public static Stream<String> all() {
    return Stream.of("en_us", "de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn");
  }

  public static Map<String, String> load(final String language) {
    final String path = "/assets/" + SkillsModule.MOD_ID + "/lang/" + language + ".json";
    final Map<String, String> texts = new HashMap<>();
    try (InputStream stream = TestLanguages.class.getResourceAsStream(path)) {
      if (stream == null) {
        throw new IllegalStateException("Missing " + path);
      }
      Language.load(stream, texts::put);
    } catch (IOException error) {
      throw new UncheckedIOException(error);
    }
    return texts;
  }
}
