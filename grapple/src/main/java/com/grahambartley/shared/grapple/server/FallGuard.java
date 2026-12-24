package com.grahambartley.shared.grapple.server;

import com.grahambartley.shared.grapple.pull.Puller;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

public final class FallGuard {

  private static final Map<UUID, Integer> TICKS_TO_LEAVE_THE_GROUND = new HashMap<>();

  private FallGuard() {}

  public static void register() {
    ServerLivingEntityEvents.ALLOW_DAMAGE.register(FallGuard::allowDamage);
    ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> release(dead.getUuid()));
    ServerTickEvents.START_WORLD_TICK.register(FallGuard::releaseLanded);
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> TICKS_TO_LEAVE_THE_GROUND.clear());
  }

  public static void spare(final ServerPlayerEntity player) {
    player.onLanding();
    TICKS_TO_LEAVE_THE_GROUND.put(
        player.getUuid(), Puller.lagTicks(player.networkHandler.getLatency()));
  }

  private static void release(final UUID player) {
    TICKS_TO_LEAVE_THE_GROUND.remove(player);
  }

  private static boolean allowDamage(
      final LivingEntity hurt, final DamageSource source, final float amount) {
    return !source.isOf(DamageTypes.FALL)
        || TICKS_TO_LEAVE_THE_GROUND.remove(hurt.getUuid()) == null;
  }

  private static void releaseLanded(final ServerWorld world) {
    TICKS_TO_LEAVE_THE_GROUND
        .entrySet()
        .removeIf(
            spared -> {
              final Entity player = world.getEntity(spared.getKey());
              return player != null && spared.getValue() <= 0 && hasLanded(player);
            });
    TICKS_TO_LEAVE_THE_GROUND.replaceAll(
        (player, ticks) -> world.getEntity(player) == null ? ticks : Math.max(0, ticks - 1));
  }

  private static boolean hasLanded(final Entity player) {
    return player.isOnGround() || player.isTouchingWater();
  }
}
