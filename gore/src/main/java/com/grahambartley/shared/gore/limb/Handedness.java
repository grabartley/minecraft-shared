package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.mixin.PlayerEntityAccessor;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;

public final class Handedness {

  private Handedness() {}

  public static Arm natural(final LivingEntity entity) {
    if (entity instanceof PlayerEntity player) {
      return player.getDataTracker().get(PlayerEntityAccessor.grahambartleyGore$mainArm()) == 0
          ? Arm.LEFT
          : Arm.RIGHT;
    }
    if (entity instanceof MobEntity mob) {
      return mob.isLeftHanded() ? Arm.LEFT : Arm.RIGHT;
    }
    return Arm.RIGHT;
  }
}
