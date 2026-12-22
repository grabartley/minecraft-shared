package com.grahambartley.shared.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.spec.DeclaredSetting;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConfigRegistryTest {

  @Test
  @DisplayName("a registered spec is found by mod id and by any of its settings")
  void finds() {
    final TestSpecs specs = new TestSpecs("registry_finds");
    ConfigRegistry.register(specs.spec);
    assertEquals(Optional.of(specs.spec), ConfigRegistry.spec("registry_finds"));
    assertSame(specs.spec, ConfigRegistry.require(specs.delay));
    assertTrue(ConfigRegistry.specs().contains(specs.spec));
  }

  @Test
  @DisplayName("a second spec for the same mod is refused")
  void duplicate() {
    ConfigRegistry.register(new TestSpecs("registry_twice").spec);
    assertThrows(
        IllegalStateException.class,
        () -> ConfigRegistry.register(new TestSpecs("registry_twice").spec));
  }

  @Test
  @DisplayName("a setting outside any registered spec is a programming error")
  void unregistered() {
    assertThrows(
        IllegalStateException.class, () -> ConfigRegistry.require(DeclaredSetting.bool("x", true)));
    assertThrows(
        IllegalStateException.class,
        () -> ConfigRegistry.require(new TestSpecs("registry_never").delay));
  }
}
