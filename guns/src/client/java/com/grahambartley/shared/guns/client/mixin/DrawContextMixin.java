package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.GunBarOverlay;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DrawContext.class)
abstract class DrawContextMixin {

  @Inject(
      method =
          "drawItemInSlot(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/item/ItemStack;IILjava/lang/String;)V",
      at = @At("TAIL"))
  private void grahambartleyGuns$drawGunBars(
      final TextRenderer textRenderer,
      final ItemStack stack,
      final int x,
      final int y,
      final String countOverride,
      final CallbackInfo info) {
    GunBarOverlay.draw((DrawContext) (Object) this, stack, x, y);
  }
}
