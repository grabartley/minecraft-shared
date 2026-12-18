package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.limb.HandLimits;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.entity.ai.goal.CrossbowAttackGoal;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CrossbowAttackGoal.class)
abstract class CrossbowAttackGoalMixin {

  @Shadow @Final private HostileEntity actor;

  @ModifyReturnValue(method = "isEntityHoldingCrossbow", at = @At("RETURN"))
  private boolean grahambartleyGore$loadOnlyWithBothArms(final boolean holding) {
    return HandLimits.aims(actor, holding, Items.CROSSBOW);
  }
}
