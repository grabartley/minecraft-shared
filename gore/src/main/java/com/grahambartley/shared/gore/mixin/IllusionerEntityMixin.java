package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.limb.HandLimits;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.IllusionerEntity;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IllusionerEntity.class)
abstract class IllusionerEntityMixin {

  @Inject(method = "shootAt", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGore$shootOnlyWithBothArms(
      final LivingEntity target, final float pull, final CallbackInfo ci) {
    if (!HandLimits.wields((IllusionerEntity) (Object) this, Items.BOW)) {
      ci.cancel();
    }
  }
}
