package com.grahambartley.shared.skills.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SkillKeyNamesTest {

  @ParameterizedTest
  @CsvSource({
    "0, key.gb_skills.power_1",
    "1, key.gb_skills.power_2",
    "2, key.gb_skills.power_3",
    "3, key.gb_skills.power_4",
    "4, key.gb_skills.power_5"
  })
  @DisplayName("A power's key is named after its place on the bar, counted from one")
  void power(final int slot, final String name) {
    assertEquals(name, SkillKeyNames.power(slot));
  }
}
