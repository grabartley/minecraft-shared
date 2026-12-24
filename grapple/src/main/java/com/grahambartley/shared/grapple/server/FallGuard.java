package com.grahambartley.shared.grapple.server;

import java.util.HashSet;
import java.util.Set;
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

  private static final Set<UUID> SPARED = new HashSet<>();

  private FallGuard() {}

  public static void register() {
    ServerLivingEntityEvents.ALLOW_DAMAGE.register(FallGuard::allowDamage);
    ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> release(dead.getUuid()));
    ServerTickEvents.START_WORLD_TICK.register(FallGuard::releaseLanded);
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> SPARED.clear());
  }

  public static void spare(final ServerPlayerEntity player) {
    player.onLanding();
    SPARED.add(player.getUuid());
  }

  private static void release(final UUID player) {
    SPARED.remove(player);
  }

  private static boolean allowDamage(
      final LivingEntity hurt, final DamageSource source, final float amount) {
    return !source.isOf(DamageTypes.FALL) || !SPARED.remove(hurt.getUuid());
  }

  private static void releaseLanded(final ServerWorld world) {
    SPARED.removeIf(player -> hasLanded(world.getEntity(player)));
  }

  private static boolean hasLanded(final Entity player) {
    return player != null && (player.isOnGround() || player.isTouchingWater());
  }
}
