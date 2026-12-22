package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.LoweredGun;
import com.grahambartley.shared.guns.item.GunItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HeldItemRenderer.class)
abstract class HeldItemRendererMixin {

  @WrapOperation(
      method =
          "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/item/HeldItemRenderer;renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
  private void gbGuns$lowerWhileSprinting(
      final HeldItemRenderer renderer,
      final AbstractClientPlayerEntity player,
      final float tickDelta,
      final float pitch,
      final Hand hand,
      final float swingProgress,
      final ItemStack item,
      final float equipProgress,
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final Operation<Void> original) {
    final float equip =
        item.getItem() instanceof GunItem
            ? LoweredGun.equip(equipProgress, tickDelta)
            : equipProgress;
    original.call(
        renderer,
        player,
        tickDelta,
        pitch,
        hand,
        swingProgress,
        item,
        equip,
        matrices,
        vertexConsumers,
        light);
  }
}
