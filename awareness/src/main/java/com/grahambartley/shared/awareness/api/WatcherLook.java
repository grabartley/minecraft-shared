package com.grahambartley.shared.awareness.api;

import net.minecraft.entity.ai.brain.BlockPosLookTarget;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;

public final class WatcherLook {

  public static final long LOOK_TICKS = 10L;

  private WatcherLook() {}

  public static void face(final MobEntity mob, final Vec3d spot) {
    mob.getLookControl().lookAt(spot.x, spot.y, spot.z);
    mob.getBrain().remember(MemoryModuleType.LOOK_TARGET, new BlockPosLookTarget(spot), LOOK_TICKS);
  }
}
