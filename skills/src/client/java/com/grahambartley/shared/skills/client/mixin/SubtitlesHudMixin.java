package com.grahambartley.shared.skills.client.mixin;

import com.grahambartley.shared.skills.client.bar.PowerBarHud;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.SubtitlesHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SubtitlesHud.class, priority = 900)
abstract class SubtitlesHudMixin {

  @ModifyExpressionValue(
      method = "render",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/client/gui/DrawContext;getScaledWindowWidth()I"))
  private int gbSkills$clearThePowerBarColumn(
      final int right, @Local(argsOnly = true) final DrawContext context) {
    return Math.min(right, PowerBarHud.subtitlesRight(context));
  }

  @ModifyExpressionValue(
      method = "render",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/client/gui/DrawContext;getScaledWindowHeight()I"))
  private int gbSkills$clearThePowerBarRow(
      final int bottom, @Local(argsOnly = true) final DrawContext context) {
    return Math.min(bottom, PowerBarHud.subtitlesBottom(context));
  }
}
