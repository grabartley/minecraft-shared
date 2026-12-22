package com.grahambartley.shared.animation.client.mixin;

import com.grahambartley.shared.animation.client.api.ClipPose;
import com.grahambartley.shared.animation.client.play.ClientPlays;
import com.grahambartley.shared.animation.client.pose.HandPoser;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
abstract class HeldItemRendererMixin {

  @Inject(
      method = "renderFirstPersonItem",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/client/util/math/MatrixStack;push()V",
              ordinal = 0,
              shift = At.Shift.AFTER))
  private void gbAnimation$playInHand(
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
    final ClipPose pose = ClientPlays.pose(player, tickDelta);
    if (pose.view().isEmpty()) {
      return;
    }
    final Arm side =
        hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
    HandPoser.moveHand(matrices, pose, side);
    if (hand == Hand.MAIN_HAND && item.isEmpty()) {
      HandPoser.moveArm(matrices, pose, side);
      return;
    }
    final float shown = HandPoser.armShown(pose, side);
    if (shown > 0.0F && !player.isInvisible() && !item.isOf(Items.FILLED_MAP)) {
      matrices.push();
      HandPoser.moveArm(matrices, pose, side);
      renderArmHoldingItem(matrices, vertexConsumers, light, 1.0F - shown, 0.0F, side);
      matrices.pop();
    }
    HandPoser.moveItem(matrices, pose, side);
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
