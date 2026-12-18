package com.grahambartley.shared.config.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.network.WireValue;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SyncedConfigsTest {

  private static final TestSpecs SPECS = new TestSpecs("synced_test");

  static {
    ConfigRegistry.register(SPECS.spec);
  }

  @AfterEach
  void clear() {
    SyncedConfigs.clear();
  }

  @Test
  @DisplayName("before the first sync the spec is not synced and reads defaults")
  void unsynced() {
    assertFalse(SyncedConfigs.synced(SPECS.spec));
    assertEquals(40, SyncedConfigs.value(SPECS.delay));
  }

  @Test
  @DisplayName("a full sync starts from defaults and a change keeps the other values")
  void fullThenChange() {
    SyncedConfigs.accept(
        new WireBatch("synced_test", 0, true, Map.of("general.delay", new WireValue.Whole(80))));
    SyncedConfigs.accept(
        new WireBatch("synced_test", 0, false, Map.of("world.radius", new WireValue.Whole(5))));
    assertTrue(SyncedConfigs.synced(SPECS.spec));
    assertEquals(80, SyncedConfigs.value(SPECS.delay));
    assertEquals(5, SyncedConfigs.value(SPECS.radius));
    SyncedConfigs.accept(new WireBatch("synced_test", 0, true, Map.of()));
    assertEquals(40, SyncedConfigs.value(SPECS.delay));
  }

  @Test
  @DisplayName("unknown ids are ignored, out of range values are clamped, bad batches are dropped")
  void tolerant() {
    SyncedConfigs.accept(
        new WireBatch(
            "synced_test",
            0,
            true,
            Map.of(
                "general.delay",
                new WireValue.Whole(9000),
                "general.gone",
                new WireValue.Flag(true))));
    assertEquals(600, SyncedConfigs.value(SPECS.delay));
    SyncedConfigs.accept(
        new WireBatch("synced_test", 0, false, Map.of("general.delay", new WireValue.Flag(true))));
    assertEquals(600, SyncedConfigs.value(SPECS.delay));
    SyncedConfigs.accept(new WireBatch("not_registered", 0, true, Map.of()));
  }

  @Test
  @DisplayName("listeners hear each sync and the reset on disconnect")
  void listeners() {
    final List<String> heard = new ArrayList<>();
    final Runnable stop = SyncedConfigs.listen(heard::add);
    SyncedConfigs.accept(new WireBatch("synced_test", 0, true, Map.of()));
    SyncedConfigs.clear();
    stop.run();
    SyncedConfigs.accept(new WireBatch("synced_test", 0, true, Map.of()));
    assertEquals(List.of("synced_test", ""), heard);
  }

  @Test
  @DisplayName("client settings are never read from the synced copy")
  void clientSettingRefused() {
    assertThrows(IllegalArgumentException.class, () -> SyncedConfigs.value(SPECS.particles));
  }
}
