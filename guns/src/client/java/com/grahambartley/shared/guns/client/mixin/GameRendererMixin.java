package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.CameraShake;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {

  @Shadow @Final MinecraftClient client;

  @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"))
  private void gbGuns$shake(
      final MatrixStack matrices, final float tickDelta, final CallbackInfo info) {
    CameraShake.turn(client, matrices, tickDelta);
  }
}
