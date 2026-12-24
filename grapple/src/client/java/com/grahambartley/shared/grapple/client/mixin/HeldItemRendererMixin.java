package com.grahambartley.shared.grapple.client.mixin;

import com.grahambartley.shared.grapple.client.rope.HeldViews;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
abstract class HeldItemRendererMixin {

  @Shadow @Final private MinecraftClient client;

  @Inject(
      method =
          "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
      at = @At("HEAD"))
  private void gbGrapple$seeHeldItem(
      final LivingEntity holder,
      final ItemStack stack,
      final ModelTransformationMode mode,
      final boolean leftHanded,
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final CallbackInfo ci) {
    HeldViews.see(holder, stack, mode, leftHanded, matrices);
  }

  @Inject(
      method =
          "renderArmHoldingItem(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IFFLnet/minecraft/util/Arm;)V",
      at = @At("TAIL"))
  private void gbGrapple$seeBareArm(
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final float equipProgress,
      final float swingProgress,
      final Arm arm,
      final CallbackInfo ci) {
    HeldViews.seeBareArm(client.player, arm, matrices);
  }
}
