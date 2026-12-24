package com.grahambartley.shared.grapple.server;

import com.grahambartley.shared.grapple.pull.Puller;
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

  private static final SparedLandings SPARED = new SparedLandings();

  private FallGuard() {}

  public static void register() {
    ServerLivingEntityEvents.ALLOW_DAMAGE.register(FallGuard::allowDamage);
    ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> SPARED.spend(dead.getUuid()));
    ServerTickEvents.START_WORLD_TICK.register(FallGuard::releaseLanded);
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> SPARED.clear());
  }

  public static void spare(final ServerPlayerEntity player) {
    player.onLanding();
    SPARED.spare(player.getUuid(), Puller.lagTicks(player.networkHandler.getLatency()));
  }

  private static boolean allowDamage(
      final LivingEntity hurt, final DamageSource source, final float amount) {
    return !source.isOf(DamageTypes.FALL) || !SPARED.spend(hurt.getUuid());
  }

  private static void releaseLanded(final ServerWorld world) {
    SPARED.tick(
        player -> world.getEntity(player) != null, player -> hasLanded(world.getEntity(player)));
  }

  private static boolean hasLanded(final Entity player) {
    return player.isOnGround() || player.isTouchingWater();
  }
}
