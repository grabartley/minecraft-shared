package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CountedNameTest {

  @ParameterizedTest(name = "{1} in {0}: {2}")
  @CsvSource({
    "en_us, 0, round.other",
    "en_us, 1, round",
    "en_us, 40, round.other",
    "ru_ru, 1, round",
    "ru_ru, 3, round.few",
    "ru_ru, 5, round.many",
    "ru_ru, 21, round",
    "fr_fr, 0, round",
    "zh_cn, 1, round.other"
  })
  @DisplayName("the name takes the form its language uses for the count")
  void form(final String language, final int count, final String key) {
    final Set<String> translated = Set.of("round.few", "round.many", "round.other");
    assertEquals(key, CountedName.key("round", count, language, translated::contains));
  }

  @ParameterizedTest(name = "{1} in {0}: {2}")
  @CsvSource({"ru_ru, 3, round.other", "en_us, 1, round", "en_us, 2, round.other"})
  @DisplayName("a missing form falls back to the general plural")
  void generalPlural(final String language, final int count, final String key) {
    assertEquals(key, CountedName.key("round", count, language, "round.other"::equals));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(ints = {0, 1, 40})
  @DisplayName("an item with no plural keeps its name")
  void noPlural(final int count) {
    assertEquals("round", CountedName.key("round", count, "en_us", key -> false));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"en_us", "fr_fr", "es_es", "pt_br", "de_de"})
  @DisplayName("endless rounds read as a plain plural")
  void endless(final String language) {
    final Set<String> translated = Set.of("round.many", "round.other");
    assertEquals(
        "round.other",
        CountedName.key("round", CountedName.ENDLESS, language, translated::contains));
  }
}
