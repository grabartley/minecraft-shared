package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.client.CountedName.Keys;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CountedNameTest {

  private static final Keys ENGLISH = new Keys("en_us", Set.of("round", "round.other"));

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
    final Keys every =
        new Keys(language, Set.of("round", "round.few", "round.many", "round.other"));
    assertEquals(key, CountedName.key("round", count, every, ENGLISH));
  }

  @ParameterizedTest(name = "{1} in {0}: {2}")
  @CsvSource({"ru_ru, 3, round.other", "en_us, 1, round", "en_us, 2, round.other"})
  @DisplayName("a missing form falls back to the general plural")
  void generalPlural(final String language, final int count, final String key) {
    final Keys general = new Keys(language, Set.of("round", "round.other"));
    assertEquals(key, CountedName.key("round", count, general, ENGLISH));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"en_us", "zh_cn", "de_de", "ru_ru"})
  @DisplayName("a name with no plural in its own language never borrows the English one")
  void noPlural(final String language) {
    final Keys singular = new Keys(language, Set.of("round"));
    assertEquals("round", CountedName.key("round", 40, singular, ENGLISH));
  }

  @ParameterizedTest(name = "{1} in {0}: {2}")
  @CsvSource({"ja_jp, 1, round", "ja_jp, 2, round.other", "fr_fr, 0, round.other"})
  @DisplayName("a name shown in English follows the English plural rule")
  void untranslated(final String language, final int count, final String key) {
    assertEquals(key, CountedName.key("round", count, new Keys(language, Set.of()), ENGLISH));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"en_us", "fr_fr", "es_es", "pt_br", "de_de"})
  @DisplayName("endless rounds read as a plain plural")
  void endless(final String language) {
    final Keys keys = new Keys(language, Set.of("round", "round.many", "round.other"));
    assertEquals("round.other", CountedName.key("round", CountedName.ENDLESS, keys, ENGLISH));
  }
}
