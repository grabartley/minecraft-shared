package com.grahambartley.shared.skills.client.mixin;

import com.grahambartley.shared.skills.client.bar.PowerBarHud;
import com.grahambartley.shared.skills.client.bar.SubtitleMove;
import com.grahambartley.shared.skills.client.bar.SubtitleStack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.SubtitlesHud;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SubtitlesHud.class)
abstract class SubtitlesHudMixin {

  @Shadow @Final private List<?> audibleEntries;

  @WrapOperation(
      method = "render",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/client/util/math/MatrixStack;translate(FFF)V"))
  private void gbSkills$clearThePowerBar(
      final MatrixStack matrices,
      final float x,
      final float y,
      final float z,
      final Operation<Void> translate,
      @Local(argsOnly = true) final DrawContext context,
      @Local(ordinal = 0) final int line,
      @Local(ordinal = 1) final int textWidth) {
    final SubtitleMove move =
        PowerBarHud.clearing(
            context, SubtitleStack.drawnAt(x, y, line, textWidth, audibleEntries.size()));
    translate.call(matrices, x - move.left(), y - move.up(), z);
  }
}
