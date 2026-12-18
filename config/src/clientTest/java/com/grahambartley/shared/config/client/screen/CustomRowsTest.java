package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.spec.Setting;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CustomRowsTest {

  @Test
  @DisplayName("a factory can only be registered for a setting that declared a custom row")
  void refusesPlainSetting() {
    final Setting<Boolean> plain = Setting.bool("plain", true);
    assertThrows(
        IllegalArgumentException.class, () -> CustomRows.register(plain, (draft, edited) -> null));
    assertTrue(CustomRows.factory(plain).isEmpty());
  }

  @Test
  @DisplayName("a registered factory is found for its setting")
  void findsFactory() {
    final Setting<Boolean> custom = Setting.bool("custom", true).customRow();
    final CustomRows.Factory factory = (draft, edited) -> null;
    CustomRows.register(custom, factory);
    assertSame(factory, CustomRows.factory(custom).orElseThrow());
  }
}
