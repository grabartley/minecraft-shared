package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.limb.HandLimits;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.entity.ai.goal.BowAttackGoal;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BowAttackGoal.class)
abstract class BowAttackGoalMixin {

  @Shadow @Final private HostileEntity actor;

  @ModifyReturnValue(method = "isHoldingBow", at = @At("RETURN"))
  private boolean grahambartleyGore$drawOnlyWithBothArms(final boolean holding) {
    return HandLimits.aims(actor, holding, Items.BOW);
  }
}
