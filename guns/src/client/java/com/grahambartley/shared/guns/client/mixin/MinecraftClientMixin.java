package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.GunInput;
import com.grahambartley.shared.guns.client.OutlineOptic;
import com.grahambartley.shared.guns.item.SwapMovement;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
abstract class MinecraftClientMixin {

  @Shadow @Nullable public ClientPlayerEntity player;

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

  @WrapWithCondition(
      method = "doItemUse",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/item/HeldItemRenderer;resetEquipProgress(Lnet/minecraft/util/Hand;)V"))
  private boolean gbGuns$keepGunStill(final HeldItemRenderer renderer, final Hand hand) {
    return SwapMovement.plays(player, player.getStackInHand(hand));
  }

  @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
  private void gbGuns$noMelee(final CallbackInfoReturnable<Boolean> info) {
    if (GunInput.controls((MinecraftClient) (Object) this)) {
      info.setReturnValue(false);
    }
  }

  @ModifyReturnValue(method = "hasOutline", at = @At("RETURN"))
  private boolean gbGuns$outlineCreatures(final boolean outlined, final Entity entity) {
    return outlined || OutlineOptic.shows(player, entity);
  }

  @ModifyVariable(method = "handleBlockBreaking", at = @At("HEAD"), argsOnly = true)
  private boolean gbGuns$noBreaking(final boolean breaking) {
    return breaking && !GunInput.controls((MinecraftClient) (Object) this);
  }
}
