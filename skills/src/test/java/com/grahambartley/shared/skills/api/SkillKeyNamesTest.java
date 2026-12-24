package com.grahambartley.shared.skills.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SkillKeyNamesTest {

  private static List<String> names() {
    return Stream.concat(
            IntStream.range(0, PowerBar.SLOTS).mapToObj(SkillKeyNames::power),
            Stream.of(SkillKeyNames.PAGE, SkillKeyNames.SCREEN))
        .toList();
  }

  @Test
  @DisplayName("The names stay the ones players' saved keys are stored under")
  void savedNames() {
    assertEquals(
        List.of(
            "key.gb_skills.power_1",
            "key.gb_skills.power_2",
            "key.gb_skills.power_3",
            "key.gb_skills.power_4",
            "key.gb_skills.power_5",
            "key.gb_skills.page",
            "key.gb_skills.screen"),
        names());
  }

  @DisplayName("Every key has a text in every language")
  @ParameterizedTest
  @ValueSource(strings = {"en_us", "de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn"})
  void texts(final String language) throws IOException {
    try (InputStream file =
        SkillKeyNames.class.getResourceAsStream("/assets/gb_skills/lang/" + language + ".json")) {
      final JsonObject lang =
          JsonParser.parseString(new String(file.readAllBytes(), StandardCharsets.UTF_8))
              .getAsJsonObject();
      names().forEach(name -> assertTrue(lang.has(name), name));
    }
  }
}
