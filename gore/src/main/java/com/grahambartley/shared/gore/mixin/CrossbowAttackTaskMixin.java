package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.limb.HandLimits;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.ai.brain.task.CrossbowAttackTask;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CrossbowAttackTask.class)
abstract class CrossbowAttackTaskMixin {

  @ModifyReturnValue(
      method =
          "shouldRun(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/mob/MobEntity;)Z",
      at = @At("RETURN"))
  private boolean grahambartleyGore$loadOnlyWithBothArms(
      final boolean runs, @Local(argsOnly = true) final MobEntity entity) {
    return HandLimits.aims(entity, runs, Items.CROSSBOW);
  }
}
