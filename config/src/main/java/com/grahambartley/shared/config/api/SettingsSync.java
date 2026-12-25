package com.grahambartley.shared.config.api;

import com.grahambartley.shared.config.network.ConfigSync;
import com.grahambartley.shared.config.network.ConfigSyncPayload;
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
    SettingValues held = null;
    for (final WireBatch batch : batches(declared, payloads)) {
      final SettingValues before =
          held == null ? SettingValues.defaults(declared.worldSettings()) : held;
      held = ConfigSync.apply(declared, before, batch).orElse(held);
    }
    return Optional.ofNullable(held);
  }

  private static List<WireBatch> batches(
      final DeclaredSpec spec, final Collection<? extends CustomPayload> payloads) {
    return payloads.stream()
        .filter(ConfigSyncPayload.class::isInstance)
        .flatMap(payload -> ((ConfigSyncPayload) payload).batch().stream())
        .filter(batch -> batch.modId().equals(spec.modId()))
        .toList();
  }
}
