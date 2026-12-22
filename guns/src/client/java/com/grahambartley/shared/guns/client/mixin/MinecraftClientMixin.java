package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.GunInput;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
abstract class MinecraftClientMixin {

  @Inject(method = "handleInputEvents", at = @At("HEAD"))
  private void gbGuns$takeGunPresses(final CallbackInfo info) {
    GunInput.beforeInput((MinecraftClient) (Object) this);
  }

  @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
  private void gbGuns$useGun(final CallbackInfo info) {
    if (GunInput.heldUse((MinecraftClient) (Object) this)) {
      info.cancel();
    }
  }

  @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
  private void gbGuns$noMelee(final CallbackInfoReturnable<Boolean> info) {
    if (GunInput.controls((MinecraftClient) (Object) this)) {
      info.setReturnValue(false);
    }
  }

  @ModifyVariable(method = "handleBlockBreaking", at = @At("HEAD"), argsOnly = true)
  private boolean gbGuns$noBreaking(final boolean breaking) {
    return breaking && !GunInput.controls((MinecraftClient) (Object) this);
  }
}
