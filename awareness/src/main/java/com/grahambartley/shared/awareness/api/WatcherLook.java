package com.grahambartley.shared.awareness.api;

import net.minecraft.entity.ai.brain.BlockPosLookTarget;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

public final class WatcherLook {

  public static final long LOOK_TICKS = 10L;

  private WatcherLook() {}

  public static void face(final MobEntity mob, final Vec3d spot) {
    mob.getLookControl().lookAt(spot.x, spot.y, spot.z);
    mob.getBrain().remember(MemoryModuleType.LOOK_TARGET, new BlockPosLookTarget(spot), LOOK_TICKS);
  }

  public static void faceWhileSearching(
      final AwarenessChannel channel, final MobEntity mob, final ServerPlayerEntity player) {
    final Watcher watcher = Watcher.of(mob);
    if (channel.searches(watcher, player)) {
      channel.lastSighting(watcher, player).ifPresent(seen -> face(mob, seen.at()));
    }
  }
}
