package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.wound.FirstPersonArm;
import com.grahambartley.shared.gore.client.wound.WoundedRigs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
abstract class HeldItemRendererMixin {

  @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGore$noItemInALostHand(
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
      final CallbackInfo ci) {
    final Arm arm =
        hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
    final BodyPart part = BodyPart.arm(arm);
    if (!Bodies.missing(player, part)) {
      return;
    }
    if (FirstPersonArm.showsLimb(
        WoundedRigs.limbs(player), part, player.isInvisible(), player.isUsingSpyglass())) {
      matrices.push();
      renderArmHoldingItem(matrices, vertexConsumers, light, 0.0F, 0.0F, arm);
      matrices.pop();
    }
    ci.cancel();
  }

  @Inject(method = "renderArm", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGore$noLostArm(
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final Arm arm,
      final CallbackInfo ci) {
    final ClientPlayerEntity player = MinecraftClient.getInstance().player;
    if (player != null && Bodies.missing(player, BodyPart.arm(arm))) {
      ci.cancel();
    }
  }

  @Shadow
  private void renderArmHoldingItem(
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final float equipProgress,
      final float swingProgress,
      final Arm arm) {
    throw new AssertionError();
  }
}
