package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigSectionTest {

  @ParameterizedTest
  @ValueSource(strings = {"status", "reset", "help", "Upper", "1st", "with-dash"})
  @DisplayName("reserved command words and ids that are not lower case words are refused")
  void refusesBadIds(final String id) {
    assertThrows(IllegalArgumentException.class, () -> ConfigSection.world(id));
  }

  @Test
  @DisplayName("lang keys follow the spec prefix unless the section overrides them")
  void langKeys() {
    final ConfigSection plain = ConfigSection.world("combat", Setting.bool("a", true));
    final ConfigSection renamed =
        ConfigSection.client("look", Setting.bool("b", true)).langKey("old.look").jsonKey("Look");
    ConfigSpec.builder("m").add(plain).add(renamed).build();
    assertEquals("config.m.combat.title", plain.titleKey());
    assertEquals("config.m.combat.description", plain.descriptionKey());
    assertEquals("old.look.title", renamed.titleKey());
    assertEquals("Look", renamed.jsonKey());
    assertEquals("m", plain.modId());
    assertThrows(IllegalStateException.class, () -> plain.jsonKey("x"));
  }
}
