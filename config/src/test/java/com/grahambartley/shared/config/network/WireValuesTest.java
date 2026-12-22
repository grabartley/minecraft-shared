package com.grahambartley.shared.config.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.TestSpecs.Mode;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WireValuesTest {

  private final TestSpecs specs = new TestSpecs();
  private final List<DeclaredSetting<?>> scope = specs.spec.worldSettings();

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("every world value goes to the wire by id and resolves back")
  void roundTrip() {
    final SettingValues values = SettingValues.defaults(scope).with(specs.mode, Mode.EVERYONE);
    final Map<String, WireValue> wire = WireValues.of(scope, values);
    assertEquals(scope.size(), wire.size());
    final WireValues.Resolved resolved = WireValues.resolve(scope, wire);
    assertTrue(resolved.refusal().isEmpty());
    assertEquals(Mode.EVERYONE, resolved.values().get(specs.mode));
    assertEquals(40, resolved.values().get(specs.delay));
  }

  @Test
  @DisplayName("an unknown setting refuses the whole batch")
  void unknownSetting() {
    final WireValues.Resolved resolved =
        WireValues.resolve(
            scope,
            Map.of(
                "general.delay",
                new WireValue.Whole(5),
                "visuals.particles",
                new WireValue.Flag(true)));
    assertTrue(resolved.values().isEmpty());
    assertEquals(
        "The server has no setting called visuals.particles",
        resolved.refusal().orElseThrow().getString());
  }

  @Test
  @DisplayName("a value of the wrong kind refuses the batch")
  void wrongKind() {
    final WireValues.Resolved resolved =
        WireValues.resolve(scope, Map.of("general.delay", new WireValue.Flag(true)));
    assertEquals(
        "config.test_mod.general.delay: that kind of value does not fit",
        resolved.refusal().orElseThrow().getString());
  }

  @Test
  @DisplayName("a non-finite number refuses the batch")
  void nonFinite() {
    final WireValues.Resolved resolved =
        WireValues.resolve(
            scope, Map.of("general.chance", new WireValue.Fraction(Double.POSITIVE_INFINITY)));
    assertEquals(
        "config.test_mod.general.chance: Must be a number",
        resolved.refusal().orElseThrow().getString());
  }

  @Test
  @DisplayName("only the edited settings go out when sending a change")
  void changesOnly() {
    assertEquals(
        Map.of("general.delay", new WireValue.Whole(9)), WireValues.of(Map.of(specs.delay, 9)));
  }
}
