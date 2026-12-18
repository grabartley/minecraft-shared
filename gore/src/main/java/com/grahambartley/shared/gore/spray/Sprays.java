package com.grahambartley.shared.gore.spray;

import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.bleed.Wounds;
import com.grahambartley.shared.gore.sever.BlowReading;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;

public final class Sprays {

  private Sprays() {}

  public static void register() {
    PayloadTypeRegistry.playS2C().register(SprayPayload.ID, SprayPayload.CODEC);
    ServerLivingEntityEvents.AFTER_DAMAGE.register(
        (entity, source, base, taken, blocked) -> {
          if (!blocked && taken > 0.0F) {
            onHit(entity, source);
          }
        });
    ServerLivingEntityEvents.AFTER_DEATH.register(Sprays::onHit);
  }

  public static void spray(
      final LivingEntity entity, final Spray spray, final float yaw, final float entryShare) {
    send(entity, new SprayPayload(entity.getId(), spray, yaw, entryShare, false));
  }

  public static void sever(final LivingEntity entity, final float yaw) {
    send(
        entity,
        new SprayPayload(
            entity.getId(), SprayRules.onSever(Wounds.bleeds(entity)), yaw, Float.NaN, true));
  }

  public static float yaw(final LivingEntity entity, final DamageSource source) {
    final Entity from = source.getSource() != null ? source.getSource() : source.getAttacker();
    return from == null
        ? Float.NaN
        : SprayRules.sprayYaw(entity.getX() - from.getX(), entity.getZ() - from.getZ());
  }

  public static float entryShare(final LivingEntity entity, final DamageSource source) {
    final Entity direct = source.getSource();
    return direct != null && direct.getType().isIn(BlowReading.SHOTS)
        ? SprayRules.entryShare(direct.getY(), entity.getY(), entity.getHeight())
        : Float.NaN;
  }

  private static void onHit(final LivingEntity entity, final DamageSource source) {
    if (entity.getWorld().isClient()) {
      return;
    }
    final Optional<Spray> sprayed =
        GoreEvents.SPRAY
            .invoker()
            .spray(
                entity,
                source,
                SprayRules.onHit(Wounds.bleeds(entity), BlowReading.read(source, entity)));
    sprayed.ifPresent(
        spray -> spray(entity, spray, yaw(entity, source), entryShare(entity, source)));
  }

  private static void send(final LivingEntity entity, final SprayPayload payload) {
    if (entity.getWorld().isClient()) {
      return;
    }
    if (entity instanceof ServerPlayerEntity player) {
      sendTo(player, payload);
    }
    PlayerLookup.tracking(entity).forEach(watcher -> sendTo(watcher, payload));
  }

  private static void sendTo(final ServerPlayerEntity player, final SprayPayload payload) {
    if (ServerPlayNetworking.canSend(player, SprayPayload.ID)) {
      ServerPlayNetworking.send(player, payload);
    }
  }
}
