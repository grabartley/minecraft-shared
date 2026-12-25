package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.TestSpecs;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeclaredSettingTest {

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("a bad key or an invalid default is refused when declared")
  void refusesBadDeclarations() {
    assertThrows(IllegalArgumentException.class, () -> DeclaredSetting.bool("9lives", true));
    assertThrows(IllegalArgumentException.class, () -> DeclaredSetting.bool("has space", true));
    assertThrows(
        IllegalArgumentException.class, () -> DeclaredSetting.decimal("x", 0.33, 0, 1, 0.1));
  }

  @Test
  @DisplayName("an out of range default is refused, not clamped")
  void refusesOutOfRangeDefault() {
    assertThrows(IllegalArgumentException.class, () -> DeclaredSetting.integer("x", 99, 0, 10));
  }

  @Test
  @DisplayName("once in a spec, the id, lang keys and wording come from the section")
  void bound() {
    final TestSpecs specs = new TestSpecs();
    assertEquals("general.delay", specs.delay.id());
    assertEquals("config.test_mod.general.delay", specs.delay.langStem());
    assertEquals("config.test_mod.general.delay.description", specs.delay.descriptionKey());
    assertEquals("1 to 600 ticks, default 40", specs.delay.hint().getString());
    assertEquals("40 ticks", specs.delay.shown(40).getString());
    assertEquals(Optional.empty(), specs.delay.problem(40));
    assertFalse(specs.delay.client());
    assertTrue(specs.particles.client());
  }

  @Test
  @DisplayName("a setting cannot change once it belongs to a spec")
  void frozen() {
    final TestSpecs specs = new TestSpecs();
    assertThrows(IllegalStateException.class, () -> specs.delay.hidden());
    assertThrows(
        IllegalStateException.class,
        () -> DeclaredSpec.builder("other").section("a", specs.delay).build());
  }

  @Test
  @DisplayName("overrides for JSON key, lang key, moved key and flags are kept")
  void overrides() {
    final DeclaredSetting<Boolean> setting =
        DeclaredSetting.bool("glow", true)
            .jsonKey("Glow")
            .langKey("legacy.glow")
            .moved("old", "glowing")
            .restartRequired()
            .customRow();
    DeclaredSpec.builder("m").section("look", setting).build();
    assertEquals("Glow", setting.jsonKey());
    assertEquals("legacy.glow", setting.langStem());
    assertEquals(Optional.of(new DeclaredSetting.MovedFrom("old", "glowing")), setting.movedFrom());
    assertTrue(setting.needsRestart());
    assertTrue(setting.usesCustomRow());
    assertFalse(setting.isHidden());
  }

  @Test
  @DisplayName("a failing change listener does not stop the next one")
  void failingListener() {
    final List<Integer> heard = new ArrayList<>();
    final DeclaredSetting<Integer> setting =
        DeclaredSetting.integer("x", 1, 0, 5)
            .onChange(
                value -> {
                  throw new IllegalStateException("listener broke");
                })
            .onChange(heard::add);
    setting.changed(4);
    assertEquals(List.of(4), heard);
  }

  @Test
  @DisplayName("change listeners hear the new value")
  void listeners() {
    final List<Integer> heard = new ArrayList<>();
    final DeclaredSetting<Integer> setting =
        DeclaredSetting.integer("x", 1, 0, 5).onChange(heard::add);
    setting.changed(3);
    assertEquals(List.of(3), heard);
  }
}
