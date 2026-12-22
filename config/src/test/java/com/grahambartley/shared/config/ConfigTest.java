package com.grahambartley.shared.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.value.Figures;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigTest {

  private static final Pattern ARGUMENT = Pattern.compile("%(\\d+\\$)?s");

  @Test
  @DisplayName("module keys and ids live under the module id")
  void keys() {
    assertEquals("gb_config.reason.range", Config.key("reason.range"));
    assertEquals("gb_config:sync", Config.id("sync").toString());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn"})
  @DisplayName("every language has every module key with the same number of arguments")
  void languagesMatch(final String language) {
    final Map<String, String> english = TestLanguage.load(Config.MOD_ID, "en_us");
    final Map<String, String> other = TestLanguage.load(Config.MOD_ID, language);
    assertEquals(english.keySet(), other.keySet());
    english.forEach((key, text) -> assertEquals(arguments(text), arguments(other.get(key)), key));
  }

  @Test
  @DisplayName("every unit has wording")
  void units() {
    final Set<String> keys = TestLanguage.load(Config.MOD_ID, "en_us").keySet();
    for (final SettingUnit unit : SettingUnit.values()) {
      if (unit != SettingUnit.NONE) {
        assertTrue(keys.contains(Figures.langKey(unit)), unit.name());
      }
    }
  }

  private static int arguments(final String text) {
    final Matcher matcher = ARGUMENT.matcher(text);
    int count = 0;
    while (matcher.find()) {
      count++;
    }
    return count;
  }
}
