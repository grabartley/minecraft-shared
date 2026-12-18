package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.body.LostLimbs;
import com.grahambartley.shared.gore.client.wound.FirstPersonArm;
import com.grahambartley.shared.gore.client.wound.LimbPass;
import com.grahambartley.shared.gore.client.wound.PlayerLimbFeature;
import com.grahambartley.shared.gore.client.wound.WoundedRigs;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
abstract class PlayerEntityRendererMixin {

  @Inject(method = "setModelPose", at = @At("TAIL"))
  private void grahambartleyGore$hideLostLimbs(
      final AbstractClientPlayerEntity player, final CallbackInfo ci) {
    LostLimbs.hideNotWhole(((PlayerEntityRenderer) (Object) this).getModel(), Bodies.state(player));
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
