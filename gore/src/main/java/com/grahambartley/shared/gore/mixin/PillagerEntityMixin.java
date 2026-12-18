package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.limb.HandLimits;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.item.RangedWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PillagerEntity.class)
abstract class PillagerEntityMixin {

  @ModifyReturnValue(method = "canUseRangedWeapon", at = @At("RETURN"))
  private boolean grahambartleyGore$aimOnlyWithBothArms(
      final boolean usable, @Local(argsOnly = true) final RangedWeaponItem weapon) {
    return HandLimits.aims((PillagerEntity) (Object) this, usable, weapon);
  }
}
