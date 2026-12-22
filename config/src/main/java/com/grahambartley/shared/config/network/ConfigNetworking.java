package com.grahambartley.shared.config.network;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.access.ConfigAccess;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.world.WorldEditor;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class ConfigNetworking {

  private ConfigNetworking() {}

  public static void register() {
    PayloadTypeRegistry.playS2C().register(ConfigSyncPayload.ID, ConfigSyncPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(ConfigReplyPayload.ID, ConfigReplyPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(ConfigEditPayload.ID, ConfigEditPayload.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        ConfigEditPayload.ID, (payload, context) -> receive(payload, context.player()));
  }

  public static ConfigReplyPayload receive(
      final ConfigEditPayload payload, final ServerPlayerEntity player) {
    final ConfigReplyPayload reply = handle(payload, player);
    if (!reply.accepted()) {
      Config.LOGGER.warn(
          "Refused a settings change from {}: {}",
          player.getName().getString(),
          reply.refusal().map(Text::getString).orElse(""));
      ConfigRegistry.spec(reply.modId())
          .ifPresentOrElse(spec -> ConfigSync.send(player, spec), () -> ConfigSync.sendAll(player));
    }
    if (ServerPlayNetworking.canSend(player, ConfigReplyPayload.ID)) {
      ServerPlayNetworking.send(player, reply);
    }
    return reply;
  }

  private static ConfigReplyPayload handle(
      final ConfigEditPayload payload, final ServerPlayerEntity player) {
    final Optional<WireBatch> decoded = ConfigWire.decode(payload.body());
    if (decoded.isEmpty()) {
      return refuse("", ConfigReplyPayload.UNKNOWN_REQUEST, Config.key("reason.malformed"));
    }
    final WireBatch batch = decoded.get();
    final Optional<DeclaredSpec> spec = ConfigRegistry.spec(batch.modId());
    if (spec.isEmpty()) {
      return refuse(batch.modId(), batch.requestId(), Config.key("reason.unknown_mod"));
    }
    if (!ConfigAccess.canEdit(player)) {
      return new ConfigReplyPayload(
          batch.modId(), batch.requestId(), Optional.of(ConfigAccess.readOnlyReason()));
    }
    final WireValues.Resolved resolved =
        WireValues.resolve(spec.get().worldSettings(), batch.values());
    if (resolved.refusal().isPresent()) {
      return new ConfigReplyPayload(batch.modId(), batch.requestId(), resolved.refusal());
    }
    final EditOutcome outcome =
        WorldEditor.edit(player.getServer(), spec.get(), resolved.values(), Optional.of(player));
    return new ConfigReplyPayload(
        batch.modId(),
        batch.requestId(),
        outcome instanceof EditOutcome.Rejected rejected
            ? Optional.of(rejected.reason())
            : Optional.empty());
  }

  private static ConfigReplyPayload refuse(
      final String modId, final int requestId, final String reasonKey) {
    return new ConfigReplyPayload(modId, requestId, Optional.of(Text.translatable(reasonKey)));
  }
}
