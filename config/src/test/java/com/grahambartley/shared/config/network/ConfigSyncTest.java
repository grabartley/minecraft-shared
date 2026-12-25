package com.grahambartley.shared.config.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ConfigSyncTest {

  private static final TestSpecs SPECS = new TestSpecs("config_sync_test");
  private static final SettingValues HELD =
      SettingValues.defaults(SPECS.spec.worldSettings()).with(SPECS.radius, 5);

  static Stream<Arguments> batches() {
    return Stream.of(
        Arguments.of("a value in range", "general.delay", new WireValue.Whole(80), 80),
        Arguments.of("a value over its range", "general.delay", new WireValue.Whole(9000), 600),
        Arguments.of("an unknown setting", "general.gone", new WireValue.Flag(true), 40),
        Arguments.of("a client setting", "visuals.particles", new WireValue.Flag(false), 40));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("batches")
  @DisplayName("a change adds to the held values, and a full batch starts from the defaults")
  void applies(final String name, final String id, final WireValue value, final int delay) {
    final SettingValues changed = ConfigSync.apply(SPECS.spec, HELD, batch(false, id, value)).get();
    final SettingValues replaced = ConfigSync.apply(SPECS.spec, HELD, batch(true, id, value)).get();

    assertEquals(delay, changed.get(SPECS.delay));
    assertEquals(5, changed.get(SPECS.radius));
    assertEquals(delay, replaced.get(SPECS.delay));
    assertEquals(16, replaced.get(SPECS.radius));
  }

  @Test
  @DisplayName("a batch with a value of the wrong kind is dropped whole")
  void dropsAWrongKind() {
    assertEquals(
        Optional.empty(),
        ConfigSync.apply(SPECS.spec, HELD, batch(true, "general.delay", new WireValue.Flag(true))));
  }

  @Test
  @DisplayName("a full batch carries every world setting back to the same values")
  void carriesEverySetting() {
    final WireBatch full = ConfigSync.full(SPECS.spec, HELD);

    assertEquals(SPECS.spec.worldSettings().size(), full.values().size());
    assertEquals(
        5, ConfigSync.apply(SPECS.spec, HELD.with(SPECS.radius, 9), full).get().get(SPECS.radius));
  }

  private static WireBatch batch(final boolean full, final String id, final WireValue value) {
    return new WireBatch("config_sync_test", 0, full, Map.of(id, value));
  }
}
