package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.client.body.LostLimbs;
import com.grahambartley.shared.gore.client.body.PartChanges;
import com.grahambartley.shared.gore.client.wound.FirstPersonArm;
import com.grahambartley.shared.gore.client.wound.LimbPass;
import com.grahambartley.shared.gore.client.wound.PlayerLimbFeature;
import com.grahambartley.shared.gore.client.wound.VanillaBody;
import com.grahambartley.shared.gore.client.wound.WoundedRigs;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.util.List;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerEntityRenderer.class)
abstract class PlayerEntityRendererMixin {

  @WrapMethod(
      method =
          "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V")
  private void grahambartleyGore$showLostLimbsAgainAfterward(
      final AbstractClientPlayerEntity player,
      final float yaw,
      final float tickDelta,
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final Operation<Void> original,
      @Share("changes") final LocalRef<PartChanges> changes) {
    try {
      original.call(player, yaw, tickDelta, matrices, vertexConsumers, light);
    } finally {
      grahambartleyGore$restore(changes);
    }
  }

  @WrapMethod(method = "renderArm")
  private void grahambartleyGore$showLostArmAgainAfterward(
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final AbstractClientPlayerEntity player,
      final ModelPart arm,
      final ModelPart sleeve,
      final Operation<Void> original,
      @Share("changes") final LocalRef<PartChanges> changes) {
    try {
      original.call(matrices, vertexConsumers, light, player, arm, sleeve);
    } finally {
      grahambartleyGore$restore(changes);
    }
  }

  @WrapOperation(
      method = {
        "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
        "renderArm"
      },
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/entity/PlayerEntityRenderer;setModelPose(Lnet/minecraft/client/network/AbstractClientPlayerEntity;)V"))
  private void grahambartleyGore$hideLostLimbs(
      final PlayerEntityRenderer renderer,
      final AbstractClientPlayerEntity player,
      final Operation<Void> original,
      @Share("changes") final LocalRef<PartChanges> changes) {
    original.call(renderer, player);
    final BodyState body = Bodies.state(player);
    if (body.whole()) {
      return;
    }
    VanillaBody.of(renderer.getModel())
        .ifPresent(
            vanilla -> {
              final PartChanges hidden = new PartChanges();
              changes.set(hidden);
              LostLimbs.hideNotWhole(vanilla.parts(), body, hidden);
            });
  }

  @Unique
  private static void grahambartleyGore$restore(final LocalRef<PartChanges> changes) {
    if (changes.get() != null) {
      changes.get().restore();
    }
  }

  @WrapOperation(
      method = "renderArm",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/model/ModelPart;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;II)V",
              ordinal = 0))
  private void grahambartleyGore$limbModelInFirstPerson(
      final ModelPart arm,
      final MatrixStack matrices,
      final VertexConsumer buffer,
      final int light,
      final int overlay,
      final Operation<Void> original,
      @Local(argsOnly = true) final VertexConsumerProvider vertexConsumers,
      @Local(argsOnly = true) final AbstractClientPlayerEntity player) {
    final BodyPart part =
        BodyPart.arm(arm == ((PlayerEntityRenderer) (Object) this).getModel().rightArm);
    final List<LimbPass> passes = FirstPersonArm.passes(WoundedRigs.limbs(player), part);
    if (!passes.isEmpty()) {
      passes.forEach(
          pass ->
              PlayerLimbFeature.draw(
                  matrices, vertexConsumers, player, pass, part, arm, light, overlay));
    } else {
      original.call(arm, matrices, buffer, light, overlay);
    }
  }
}
