package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.GunInput;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
abstract class ClientPlayerInteractionManagerMixin {

  @Inject(method = "interactItem", at = @At("RETURN"))
  private void gbGuns$raiseOffHand(
      final PlayerEntity player, final Hand hand, final CallbackInfoReturnable<ActionResult> info) {
    GunInput.used(player, hand, info.getReturnValue());
  }
}
