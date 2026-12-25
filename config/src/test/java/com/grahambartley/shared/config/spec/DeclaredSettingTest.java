package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.TestSpecs;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DeclaredSettingTest {

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("a bad key or an invalid or out of range default is refused when declared")
  void refusesBadDeclarations() {
    assertThrows(IllegalArgumentException.class, () -> DeclaredSetting.bool("9lives", true));
    assertThrows(IllegalArgumentException.class, () -> DeclaredSetting.bool("has space", true));
    assertThrows(
        IllegalArgumentException.class, () -> DeclaredSetting.decimal("x", 0.33, 0, 1, 0.1));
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
  @DisplayName("a world listener hears the server and value even once the spec is built")
  void worldListener() {
    final MinecraftServer server = mock(MinecraftServer.class);
    final List<Object> heard = new ArrayList<>();
    final TestSpecs specs = new TestSpecs();
    specs.delay.onWorldChange(
        (from, value) -> {
          throw new IllegalStateException("listener broke");
        });
    specs.delay.onWorldChange((from, value) -> heard.addAll(List.of(from, value)));
    specs.delay.changed(server, 80);
    assertEquals(List.of(server, 80), heard);
  }

  @ParameterizedTest
  @ValueSource(strings = {"a..b", "a.", ".a", "a b.c", "1st.a"})
  @DisplayName("a dotted key with an empty or unreadable part is refused")
  void refusesBadDottedKeys(final String key) {
    assertThrows(IllegalArgumentException.class, () -> DeclaredSetting.bool(key, true));
  }

  @Test
  @DisplayName("a dotted key keeps its dots in the id, lang keys and JSON path")
  void dottedKey() {
    final DeclaredSetting<Integer> gold = DeclaredSetting.integer("pickDuration.gold", 40, 1, 99);
    final DeclaredSetting<Integer> share =
        DeclaredSetting.integer("crewShare.1", 100, 10, 100)
            .jsonKey("shares.1")
            .moved("old", "a.b");
    DeclaredSpec.builder("m").section("locks", gold, share).build();
    assertEquals(List.of("pickDuration", "gold"), gold.words());
    assertEquals("locks.pickDuration.gold", gold.id());
    assertEquals("config.m.locks.pickDuration.gold", gold.langStem());
    assertEquals("locks.pickDuration.gold", gold.jsonPath().toString());
    assertEquals("locks.shares.1", share.jsonPath().toString());
    assertEquals("old.a.b", share.movedFrom().orElseThrow().path().toString());
  }
}
