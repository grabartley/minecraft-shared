package com.grahambartley.shared.config.network;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import com.grahambartley.shared.config.world.WorldConfigs;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ConfigSync {

  private ConfigSync() {}

  public static WireBatch full(final ConfigSpec spec, final ConfigValues values) {
    return new WireBatch(
        spec.modId(),
        ConfigReplyPayload.UNKNOWN_REQUEST,
        true,
        WireValues.of(spec.worldSettings(), values));
  }

  public static WireBatch changed(
      final ConfigSpec spec, final List<Setting<?>> changed, final ConfigValues values) {
    return new WireBatch(
        spec.modId(), ConfigReplyPayload.UNKNOWN_REQUEST, false, WireValues.of(changed, values));
  }

  public static void sendAll(final ServerPlayerEntity player) {
    ConfigRegistry.specs().forEach(spec -> send(player, spec));
  }

  public static void send(final ServerPlayerEntity player, final ConfigSpec spec) {
    if (!spec.worldSettings().isEmpty()
        && ServerPlayNetworking.canSend(player, ConfigSyncPayload.ID)) {
      ServerPlayNetworking.send(
          player, ConfigSyncPayload.of(full(spec, WorldConfigs.values(spec))));
    }
  }

  public static void sendChanged(
      final MinecraftServer server,
      final ConfigSpec spec,
      final List<Setting<?>> changed,
      final ConfigValues values) {
    if (changed.isEmpty()) {
      return;
    }
    final ConfigSyncPayload payload = ConfigSyncPayload.of(changed(spec, changed, values));
    for (final ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
      if (ServerPlayNetworking.canSend(player, ConfigSyncPayload.ID)) {
        ServerPlayNetworking.send(player, payload);
      }
    }
  }
}
