package com.grahambartley.shared.config.value;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestSpecs;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SettingValuesTest {

  private final TestSpecs specs = new TestSpecs();
  private final SettingValues defaults = SettingValues.defaults(specs.spec.worldSettings());

  @Test
  @DisplayName("defaults hold every setting's default")
  void defaults() {
    assertEquals(40, defaults.get(specs.delay));
    assertTrue(defaults.has(specs.radius));
    assertFalse(defaults.has(specs.particles));
  }

  @Test
  @DisplayName("with returns a new copy and leaves the original alone")
  void immutable() {
    final SettingValues changed = defaults.with(specs.delay, 80);
    assertEquals(80, changed.get(specs.delay));
    assertEquals(40, defaults.get(specs.delay));
    assertNotEquals(defaults, changed);
    assertEquals(changed, defaults.withRaw(Map.of(specs.delay, 80)));
  }

  @Test
  @DisplayName("a setting outside these values is refused")
  void outsideScope() {
    assertThrows(IllegalArgumentException.class, () -> defaults.get(specs.particles));
    assertThrows(IllegalArgumentException.class, () -> defaults.with(specs.particles, false));
  }
}
