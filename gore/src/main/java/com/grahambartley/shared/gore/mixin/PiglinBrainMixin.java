package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.limb.HandLimits;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.PiglinBrain;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PiglinBrain.class)
abstract class PiglinBrainMixin {

  @ModifyReturnValue(method = "isHoldingCrossbow", at = @At("RETURN"))
  private static boolean grahambartleyGore$keepBackOnlyWithBothArms(
      final boolean holding, @Local(argsOnly = true) final LivingEntity entity) {
    return HandLimits.aims(entity, holding, Items.CROSSBOW);
  }
}
