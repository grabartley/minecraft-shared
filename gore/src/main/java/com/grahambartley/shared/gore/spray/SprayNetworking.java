package com.grahambartley.shared.gore.spray;

import com.grahambartley.shared.gore.api.Blow;
import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.api.Spray;
import com.grahambartley.shared.gore.api.Sprays;
import com.grahambartley.shared.gore.bleed.Bleeding;
import com.grahambartley.shared.gore.sever.BlowAim;
import com.grahambartley.shared.gore.sever.BlowReading;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;

public final class SprayNetworking {

  private SprayNetworking() {}

  public static void register() {
    PayloadTypeRegistry.playS2C().register(SprayPayload.ID, SprayPayload.CODEC);
  }

  public static void sever(final LivingEntity entity, final float yaw) {
    send(
        entity,
        new SprayPayload(
            entity.getId(), SprayRules.onSever(Bleeding.bleeds(entity)), yaw, Float.NaN, true));
  }

  public static void onHit(final LivingEntity entity, final DamageSource source, final Blow blow) {
    final Optional<Spray> sprayed =
        GoreEvents.SPRAY
            .invoker()
            .spray(entity, source, SprayRules.onHit(Bleeding.bleeds(entity), blow));
    sprayed.ifPresent(
        spray ->
            Sprays.spray(entity, spray, Sprays.yaw(entity, source), entryShare(entity, source)));
  }

  public static void send(final LivingEntity entity, final SprayPayload payload) {
    if (entity.getWorld().isClient()) {
      return;
    }
    if (entity instanceof ServerPlayerEntity player) {
      sendTo(player, payload);
    }
    PlayerLookup.tracking(entity).forEach(watcher -> sendTo(watcher, payload));
  }

  private static float entryShare(final LivingEntity entity, final DamageSource source) {
    final Entity direct = source.getSource();
    return direct != null && direct.getType().isIn(BlowReading.SHOTS)
        ? SprayRules.entryShare(BlowAim.impact(entity, direct).y, entity.getY(), entity.getHeight())
        : Float.NaN;
  }

  private static void sendTo(final ServerPlayerEntity player, final SprayPayload payload) {
    if (ServerPlayNetworking.canSend(player, SprayPayload.ID)) {
      ServerPlayNetworking.send(player, payload);
    }
  }
}
