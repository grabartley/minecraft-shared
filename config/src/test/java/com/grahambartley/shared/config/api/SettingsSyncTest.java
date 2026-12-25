package com.grahambartley.shared.config.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.network.ConfigSyncPayload;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.network.WireValue;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SettingsSyncTest {

  private static final String MOD = "settings_sync_test";
  private static final TestSpecs SPECS = new TestSpecs(MOD);
  private static final CustomPayload FULL =
      settings(MOD, true, Map.of("general.delay", new WireValue.Whole(80)));
  private static final CustomPayload CHANGE =
      settings(MOD, false, Map.of("world.radius", new WireValue.Whole(5)));
  private static final CustomPayload REFUSED =
      settings(MOD, false, Map.of("general.delay", new WireValue.Flag(true)));
  private static final CustomPayload OTHER_MOD =
      settings("another_mod", true, Map.of("general.delay", new WireValue.Whole(9)));
  private static final CustomPayload BROKEN = new ConfigSyncPayload(new byte[] {9, 9, 9});
  private static final CustomPayload OTHER_KIND =
      () -> new CustomPayload.Id<>(Identifier.of(MOD, "other"));

  static Stream<Arguments> sent() {
    return Stream.of(
        Arguments.of("a full sync", List.of(FULL), 80, 16),
        Arguments.of("a change after a full sync", List.of(FULL, CHANGE), 80, 5),
        Arguments.of("a full sync after a change", List.of(CHANGE, FULL), 80, 16),
        Arguments.of("a change on its own", List.of(CHANGE), 40, 5),
        Arguments.of("a refused change", List.of(REFUSED, FULL, REFUSED), 80, 16),
        Arguments.of("payloads for others", List.of(FULL, OTHER_MOD, OTHER_KIND, BROKEN), 80, 16));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("sent")
  @DisplayName("a player holds what the payloads for the spec add up to")
  void addsUpThePayloads(
      final String name, final List<CustomPayload> payloads, final int delay, final int radius) {
    final ConfigValues held = SettingsSync.received(SPECS.spec, payloads).orElseThrow();

    assertEquals(delay, held.get(SPECS.delay));
    assertEquals(radius, held.get(SPECS.radius));
  }

  @Test
  @DisplayName("a player with no accepted settings for the spec holds nothing, as the client does")
  void nothingForTheSpec() {
    assertEquals(
        Optional.empty(),
        SettingsSync.received(SPECS.spec, List.of(OTHER_MOD, OTHER_KIND, BROKEN, REFUSED)));
  }

  private static CustomPayload settings(
      final String modId, final boolean full, final Map<String, WireValue> values) {
    return ConfigSyncPayload.of(new WireBatch(modId, 0, full, values));
  }
}
