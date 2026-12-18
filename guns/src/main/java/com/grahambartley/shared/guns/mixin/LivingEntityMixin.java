package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.fire.BulletEntity;
import com.grahambartley.shared.guns.item.HolderSpeed;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {

  @Inject(method = "blockedByShield", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGuns$pierceShield(
      final DamageSource source, final CallbackInfoReturnable<Boolean> info) {
    if (BulletEntity.piercesShields(source)) {
      info.setReturnValue(false);
    }
  }

  @Inject(method = "tick", at = @At("TAIL"))
  private void grahambartleyGuns$holderSpeed(final CallbackInfo info) {
    HolderSpeed.tick((LivingEntity) (Object) this);
  }
}
