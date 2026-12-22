package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.LoweredGun;
import com.grahambartley.shared.guns.item.GunItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HeldItemRenderer.class)
abstract class HeldItemRendererMixin {

  @WrapOperation(
      method = "renderFirstPersonItem",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/item/HeldItemRenderer;applyEquipOffset(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/util/Arm;F)V"))
  private void gbGuns$lowerWhileSprinting(
      final HeldItemRenderer renderer,
      final MatrixStack matrices,
      final Arm arm,
      final float equipProgress,
      final Operation<Void> original,
      @Local(argsOnly = true) final ItemStack item,
      @Local(argsOnly = true, ordinal = 0) final float tickDelta) {
    original.call(renderer, matrices, arm, equipProgress);
    if (item.getItem() instanceof GunItem) {
      LoweredGun.apply(matrices, arm, tickDelta);
    }
  }
}
