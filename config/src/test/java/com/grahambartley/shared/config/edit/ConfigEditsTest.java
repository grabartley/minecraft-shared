package com.grahambartley.shared.config.edit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConfigEditsTest {

  private final TestSpecs specs = new TestSpecs();
  private final List<DeclaredSetting<?>> scope = specs.spec.worldSettings();
  private final SettingValues base = SettingValues.defaults(scope);

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  private static Map<DeclaredSetting<?>, Object> edits(final Object... pairs) {
    final Map<DeclaredSetting<?>, Object> edits = new LinkedHashMap<>();
    for (int index = 0; index < pairs.length; index += 2) {
      edits.put((DeclaredSetting<?>) pairs[index], pairs[index + 1]);
    }
    return edits;
  }

  @Test
  @DisplayName("a valid edit is applied and only real changes are listed")
  void applies() {
    final EditOutcome outcome =
        ConfigEdits.apply(scope, base, edits(specs.delay, 80, specs.enabled, true));
    final EditOutcome.Accepted accepted = assertInstanceOf(EditOutcome.Accepted.class, outcome);
    assertEquals(80, accepted.values().get(specs.delay));
    assertEquals(List.of(specs.delay), accepted.changed());
  }

  @Test
  @DisplayName("an out of range value is refused with the range, never clamped")
  void refusesOutOfRange() {
    final EditOutcome outcome = ConfigEdits.apply(scope, base, edits(specs.delay, 601));
    final EditOutcome.Rejected rejected = assertInstanceOf(EditOutcome.Rejected.class, outcome);
    assertEquals(
        "config.test_mod.general.delay: Must be 1 to 600 ticks", rejected.reason().getString());
  }

  @Test
  @DisplayName("dependent edits in one batch pass whatever order they arrive in")
  void batchOrder() {
    final SettingValues tight = base.with(specs.low, 2).with(specs.high, 3);
    assertInstanceOf(
        EditOutcome.Accepted.class,
        ConfigEdits.apply(scope, tight, edits(specs.low, 7, specs.high, 9)));
    assertInstanceOf(
        EditOutcome.Accepted.class,
        ConfigEdits.apply(scope, tight, edits(specs.high, 9, specs.low, 7)));
  }

  @Test
  @DisplayName("a batch that breaks a rule is refused with the rule's reason")
  void ruleBroken() {
    final EditOutcome outcome = ConfigEdits.apply(scope, base, edits(specs.low, 9));
    final EditOutcome.Rejected rejected = assertInstanceOf(EditOutcome.Rejected.class, outcome);
    assertEquals("config.test_mod.general.high: test.reason.order", rejected.reason().getString());
  }

  @Test
  @DisplayName("a rule already broken before the edit does not block unrelated edits")
  void alreadyBroken() {
    final SettingValues broken = base.with(specs.low, 9).with(specs.high, 1);
    assertInstanceOf(
        EditOutcome.Accepted.class, ConfigEdits.apply(scope, broken, edits(specs.delay, 50)));
    assertEquals(1, ConfigEdits.problems(scope, broken, edits(specs.high, 2)).size());
  }

  @Test
  @DisplayName("a setting outside the scope is a programming error")
  void outsideScope() {
    assertThrows(
        IllegalArgumentException.class,
        () -> ConfigEdits.apply(scope, base, edits(specs.particles, false)));
  }

  @Test
  @DisplayName("lists are stored as sorted sets")
  void normalisesLists() {
    final EditOutcome.Accepted accepted =
        assertInstanceOf(
            EditOutcome.Accepted.class,
            ConfigEdits.apply(
                scope,
                base,
                edits(
                    specs.items,
                    List.of(Identifier.ofVanilla("torch"), Identifier.ofVanilla("stone")))));
    assertEquals(
        List.of(Identifier.ofVanilla("stone"), Identifier.ofVanilla("torch")),
        accepted.values().get(specs.items));
  }
}
