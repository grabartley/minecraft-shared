package com.grahambartley.shared.config.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientConfigsTest {

  @Test
  @DisplayName("a mod with no client settings gets empty client values without a client file")
  void noClientSettings() {
    final ConfigSpec spec =
        ConfigSpec.builder("world_only").section("general", Setting.bool("flag", true)).build();
    assertEquals(ConfigValues.defaults(spec.clientSettings()), ClientConfigs.values(spec));
  }

  @Test
  @DisplayName("reading a world setting from the client settings is refused")
  void worldSetting() {
    final TestSpecs specs = new TestSpecs();
    final IllegalArgumentException refused =
        assertThrows(IllegalArgumentException.class, () -> ClientConfigs.value(specs.radius));
    assertEquals(
        "Setting 'world.radius' is a world setting, read it from SyncedSettings",
        refused.getMessage());
  }
}
