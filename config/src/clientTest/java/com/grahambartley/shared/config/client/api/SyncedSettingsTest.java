package com.grahambartley.shared.config.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.client.SyncedConfigs;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.network.WireValue;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SyncedSettingsTest {

  private static final Setting<Integer> DELAY = Setting.integer("delay", 40, 1, 600);
  private static final Setting<Boolean> PARTICLES = Setting.bool("particles", true);
  private static final ConfigSpec SPEC =
      ConfigSpec.builder("synced_settings_test")
          .section("general", DELAY)
          .clientSection("visuals", PARTICLES)
          .build();

  static {
    SPEC.register();
  }

  @AfterEach
  void clear() {
    SyncedConfigs.clear();
  }

  @Test
  @DisplayName("a world setting reads its default until the server sends a value")
  void readsWhatTheServerSent() {
    assertEquals(40, SyncedSettings.value(DELAY));
    SyncedConfigs.accept(
        new WireBatch(
            "synced_settings_test", 0, true, Map.of("general.delay", new WireValue.Whole(80))));
    assertEquals(80, SyncedSettings.value(DELAY));
    assertEquals(80, SyncedSettings.values(SPEC).get(DELAY));
  }

  @Test
  @DisplayName("client settings are never read from the synced copy")
  void refusesAClientSetting() {
    assertThrows(IllegalArgumentException.class, () -> SyncedSettings.value(PARTICLES));
  }

  @Test
  @DisplayName("a spec is received once the server has sent it, until the player leaves")
  void received() {
    assertFalse(SyncedSettings.received(SPEC));
    SyncedConfigs.accept(
        new WireBatch(
            "synced_settings_test", 0, true, Map.of("general.delay", new WireValue.Whole(80))));
    assertTrue(SyncedSettings.received(SPEC));
    SyncedConfigs.clear();
    assertFalse(SyncedSettings.received(SPEC));
  }
}
