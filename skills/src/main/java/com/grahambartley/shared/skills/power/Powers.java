package com.grahambartley.shared.skills.power;

import com.grahambartley.shared.skills.api.PowerEnd;
import com.grahambartley.shared.skills.api.PowerRefusal;
import com.grahambartley.shared.skills.effect.SkillModifiers;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

public final class Powers {

  private Powers() {}

  public static void register() {
    PlayerCooldowns.register();
    HeldChoices.register();
    LastingPowers.register();
    Casts.register();
    PowerSigns.register();
    PayloadTypeRegistry.playC2S().register(UsePowerPayload.ID, UsePowerPayload.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        UsePowerPayload.ID,
        (payload, context) ->
            PowerCasting.press(context.player(), payload.pool(), payload.slot(), payload.heading())
                .ifPresent(refusal -> context.player().sendMessage(refusal.text(), true)));
    ServerTickEvents.END_SERVER_TICK.register(
        server -> server.getPlayerManager().getPlayerList().forEach(Powers::tick));
    ServerLivingEntityEvents.AFTER_DAMAGE.register(
        (entity, source, dealt, taken, blocked) -> {
          if (taken > 0.0F
              && entity instanceof final ServerPlayerEntity player
              && Casts.stop(player)) {
            player.sendMessage(PowerRefusal.INTERRUPTED.text(), true);
          }
        });
    ServerLivingEntityEvents.AFTER_DEATH.register(
        (entity, source) -> {
          if (entity instanceof final ServerPlayerEntity player) {
            stopAll(player, PowerEnd.DEATH);
          }
        });
    ServerPlayerEvents.LEAVE.register(player -> stopAll(player, PowerEnd.LEFT));
    ServerPlayerEvents.AFTER_RESPAWN.register(
        SkillModifiers.AFTER_COPY,
        (left, player, alive) -> {
          if (alive) {
            LastingPowers.comeBack(player);
          }
        });
    ServerLifecycleEvents.SERVER_STOPPING.register(
        server ->
            server
                .getPlayerManager()
                .getPlayerList()
                .forEach(player -> stopAll(player, PowerEnd.LEFT)));
  }

  private static void tick(final ServerPlayerEntity player) {
    HeldChoices.tick(player);
    PowerCasting.tick(player);
    LastingPowers.tick(player);
  }

  private static void stopAll(final ServerPlayerEntity player, final PowerEnd why) {
    Casts.stop(player);
    LastingPowers.endAll(player, why);
  }
}
