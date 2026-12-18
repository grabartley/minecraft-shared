package com.grahambartley.shared.gore.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public final class Translations {

  public static final Path ASSETS = Path.of("src/main/resources/assets/grahambartley_gore");
  static final int LANGUAGES = 7;

  private Translations() {}

  public static void assertEverywhere(final String key) throws IOException {
    final List<Path> langs;
    try (Stream<Path> files = Files.list(ASSETS.resolve("lang"))) {
      langs = files.toList();
    }
    assertEquals(LANGUAGES, langs.size());
    for (final Path lang : langs) {
      assertTrue(
          JsonParser.parseString(Files.readString(lang, StandardCharsets.UTF_8))
              .getAsJsonObject()
              .has(key),
          lang + " " + key);
    }
  }
}
