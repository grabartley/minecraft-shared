package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.item.GunItem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEntity.class)
abstract class MobEntityMixin {

  @Inject(method = "tryAttack", at = @At("HEAD"))
  private void grahambartleyGuns$pauseReload(
      final Entity target, final CallbackInfoReturnable<Boolean> info) {
    GunItem.attacking((MobEntity) (Object) this, Hand.MAIN_HAND);
  }
}
