package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.ClientAim;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
abstract class ClientPlayerEntityMixin {

  @Inject(method = "canSprint", at = @At("RETURN"), cancellable = true)
  private void gbGuns$noSprintAimed(final CallbackInfoReturnable<Boolean> info) {
    if ((Object) this == MinecraftClient.getInstance().player && ClientAim.blocksSprint()) {
      info.setReturnValue(false);
    }
  }
}
