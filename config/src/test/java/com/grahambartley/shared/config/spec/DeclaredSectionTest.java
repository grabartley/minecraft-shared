package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DeclaredSectionTest {

  @ParameterizedTest
  @ValueSource(strings = {"status", "reset", "help", "Upper", "1st", "with-dash"})
  @DisplayName(
      "reserved command words and ids that do not start with a lower case letter are refused")
  void refusesBadIds(final String id) {
    assertThrows(IllegalArgumentException.class, () -> DeclaredSection.world(id));
  }

  @Test
  @DisplayName("lang keys follow the spec prefix unless the section overrides them")
  void langKeys() {
    final DeclaredSection plain = DeclaredSection.world("combat", DeclaredSetting.bool("a", true));
    final DeclaredSection renamed =
        DeclaredSection.client("look", DeclaredSetting.bool("b", true))
            .langKey("old.look")
            .jsonKey("Look");
    DeclaredSpec.builder("m").add(plain).add(renamed).build();
    assertEquals("config.m.combat.title", plain.titleKey());
    assertEquals("config.m.combat.description", plain.descriptionKey());
    assertEquals("old.look.title", renamed.titleKey());
    assertEquals("Look", renamed.jsonKey());
    assertEquals("m", plain.modId());
    assertThrows(IllegalStateException.class, () -> plain.jsonKey("x"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"combat", "builtInLocks", "gate_levers", "tier2"})
  @DisplayName("an id is one word that starts with a lower case letter")
  void acceptsIds(final String id) {
    assertEquals(id, DeclaredSection.world(id).id());
  }
}
