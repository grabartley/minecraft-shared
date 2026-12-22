package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.reload.Reloading;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
abstract class PlayerEntityMixin {

  @Inject(method = "attack", at = @At("HEAD"))
  private void gbGuns$pauseReload(final Entity target, final CallbackInfo info) {
    Reloading.attacking((PlayerEntity) (Object) this, Hand.MAIN_HAND);
  }
}
