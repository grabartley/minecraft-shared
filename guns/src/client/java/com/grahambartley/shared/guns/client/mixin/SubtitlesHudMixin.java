package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.CounterSubtitles;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.hud.SubtitlesHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SubtitlesHud.class)
abstract class SubtitlesHudMixin {

  @ModifyExpressionValue(
      method = "render",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/client/gui/DrawContext;getScaledWindowHeight()I"))
  private int gbGuns$clearTheAmmoCounter(final int bottom) {
    return bottom - CounterSubtitles.lift();
  }
}
