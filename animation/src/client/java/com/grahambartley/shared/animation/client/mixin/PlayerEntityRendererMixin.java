package com.grahambartley.shared.animation.client.mixin;

import com.grahambartley.shared.animation.client.play.ClientPlays;
import com.grahambartley.shared.animation.client.pose.BodyPoser;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
abstract class PlayerEntityRendererMixin {

  @Unique private static final float gbAnimation$PLAYER_SCALE = 0.9375F;

  @WrapMethod(
      method =
          "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V")
  private void gbAnimation$restAfterward(
      final AbstractClientPlayerEntity player,
      final float yaw,
      final float tickDelta,
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final Operation<Void> original) {
    try {
      original.call(player, yaw, tickDelta, matrices, vertexConsumers, light);
    } finally {
      BodyPoser.restore();
    }
  }

  @Inject(
      method =
          "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;FFFF)V",
      at = @At("TAIL"))
  private void gbAnimation$moveRoot(
      final AbstractClientPlayerEntity player,
      final MatrixStack matrices,
      final float animationProgress,
      final float bodyYaw,
      final float tickDelta,
      final float scale,
      final CallbackInfo ci) {
    BodyPoser.moveRoot(matrices, ClientPlays.pose(player, tickDelta), gbAnimation$PLAYER_SCALE);
  }
}
