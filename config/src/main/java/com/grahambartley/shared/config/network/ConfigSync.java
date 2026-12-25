package com.grahambartley.shared.config.network;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import com.grahambartley.shared.config.world.WorldConfigs;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ConfigSync {

  private ConfigSync() {}

  public static WireBatch full(final DeclaredSpec spec, final SettingValues values) {
    return new WireBatch(
        spec.modId(),
        ConfigReplyPayload.UNKNOWN_REQUEST,
        true,
        WireValues.of(spec.worldSettings(), values));
  }

  public static WireBatch changed(
      final DeclaredSpec spec, final List<DeclaredSetting<?>> changed, final SettingValues values) {
    return new WireBatch(
        spec.modId(), ConfigReplyPayload.UNKNOWN_REQUEST, false, WireValues.of(changed, values));
  }

  public static Optional<SettingValues> apply(
      final DeclaredSpec spec, final SettingValues held, final WireBatch batch) {
    final List<DeclaredSetting<?>> scope = spec.worldSettings();
    final Map<String, WireValue> known =
        batch.values().entrySet().stream()
            .filter(entry -> spec.setting(entry.getKey()).filter(scope::contains).isPresent())
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    final WireValues.Resolved resolved = WireValues.resolve(scope, known);
    if (resolved.refusal().isPresent()) {
      Config.LOGGER.warn(
          "Ignored settings from the server for {}: {}",
          batch.modId(),
          resolved.refusal().get().getString());
      return Optional.empty();
    }
    final SettingValues base = batch.full() ? SettingValues.defaults(scope) : held;
    return Optional.of(base.withRaw(normalised(resolved.values())));
  }

  private static Map<DeclaredSetting<?>, Object> normalised(
      final Map<DeclaredSetting<?>, Object> values) {
    final Map<DeclaredSetting<?>, Object> result = new LinkedHashMap<>();
    values.forEach((setting, value) -> result.put(setting, normalise(setting, value)));
    return result;
  }

  private static <T> T normalise(final DeclaredSetting<T> setting, final Object value) {
    return setting.kind().normalise(setting.cast(value));
  }

  public static void sendAll(final ServerPlayerEntity player) {
    ConfigRegistry.specs().forEach(spec -> send(player, spec));
  }

  public static void send(final ServerPlayerEntity player, final DeclaredSpec spec) {
    if (!spec.worldSettings().isEmpty()
        && ServerPlayNetworking.canSend(player, ConfigSyncPayload.ID)) {
      ServerPlayNetworking.send(
          player, ConfigSyncPayload.of(full(spec, WorldConfigs.values(spec))));
    }
  }

  public static void sendChanged(
      final MinecraftServer server,
      final DeclaredSpec spec,
      final List<DeclaredSetting<?>> changed,
      final SettingValues values) {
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
