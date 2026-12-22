package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.GunCrosshair;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
abstract class InGameHudMixin {

  @Shadow @Final private MinecraftClient client;

  @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
  private void gbGuns$gunCrosshair(
      final DrawContext context, final RenderTickCounter counter, final CallbackInfo info) {
    if (GunCrosshair.render(client, context, counter)) {
      info.cancel();
    }
  }
}
