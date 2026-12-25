package com.grahambartley.shared.config.api;

import com.grahambartley.shared.config.network.ConfigSync;
import com.grahambartley.shared.config.network.ConfigSyncPayload;
import com.grahambartley.shared.config.network.ConfigWire;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.packet.CustomPayload;

public final class SettingsSync {

  public static final CustomPayload.Id<?> CHANNEL = ConfigSyncPayload.ID;

  private SettingsSync() {}

  public static Optional<ConfigValues> received(
      final ConfigSpec spec, final Collection<? extends CustomPayload> payloads) {
    final DeclaredSpec declared = Declared.spec(spec);
    Optional<SettingValues> held = Optional.empty();
    for (final WireBatch batch : batches(declared, payloads)) {
      final SettingValues before =
          held.orElseGet(() -> SettingValues.defaults(declared.worldSettings()));
      held = ConfigSync.apply(declared, before, batch).or(() -> Optional.of(before));
    }
    return held.map(ConfigValues.class::cast);
  }

  private static List<WireBatch> batches(
      final DeclaredSpec spec, final Collection<? extends CustomPayload> payloads) {
    return payloads.stream()
        .filter(ConfigSyncPayload.class::isInstance)
        .map(payload -> ConfigWire.decode(((ConfigSyncPayload) payload).body()))
        .flatMap(Optional::stream)
        .filter(batch -> batch.modId().equals(spec.modId()))
        .toList();
  }
}
