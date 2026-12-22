package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.effect.HeldEffects;
import com.grahambartley.shared.guns.item.Carried;
import com.grahambartley.shared.guns.reload.Reloading;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEntity.class)
abstract class MobEntityMixin {

  @Inject(method = "tick", at = @At("TAIL"))
  private void gbGuns$carryGuns(final CallbackInfo info) {
    final MobEntity mob = (MobEntity) (Object) this;
    if (!mob.getWorld().isClient()) {
      Carried.tickHands(mob);
      HeldEffects.tick(mob);
    }
  }

  @Inject(method = "tryAttack", at = @At("HEAD"))
  private void gbGuns$pauseReload(final Entity target, final CallbackInfoReturnable<Boolean> info) {
    Reloading.attacking((MobEntity) (Object) this, Hand.MAIN_HAND);
  }
}
