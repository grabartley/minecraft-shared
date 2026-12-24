package com.grahambartley.shared.skills.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestLanguages;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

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
  @MethodSource("com.grahambartley.shared.skills.TestLanguages#all")
  void texts(final String language) {
    final Map<String, String> texts = TestLanguages.load(language);
    names().forEach(name -> assertTrue(texts.containsKey(name), name));
  }
}
