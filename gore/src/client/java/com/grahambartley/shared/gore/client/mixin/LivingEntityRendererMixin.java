package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.client.body.HumanoidParts;
import com.grahambartley.shared.gore.client.body.LostLimbs;
import com.grahambartley.shared.gore.client.body.ModelSkins;
import com.grahambartley.shared.gore.client.body.PartChanges;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Optional;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {

  @Shadow protected M model;

  @Unique private final PartChanges grahambartleyGore$changes = new PartChanges();

  @Unique private EntityModel<?> grahambartleyGore$partsOf;

  @Unique private Optional<HumanoidParts> grahambartleyGore$parts = Optional.empty();

  @WrapMethod(
      method =
          "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V")
  private void grahambartleyGore$showLostLimbsAgainAfterward(
      final T entity,
      final float yaw,
      final float tickDelta,
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final Operation<Void> original) {
    try {
      original.call(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    } finally {
      grahambartleyGore$changes.restore();
    }
  }

  @Inject(
      method =
          "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/entity/model/EntityModel;setAngles(Lnet/minecraft/entity/Entity;FFFFF)V",
              shift = At.Shift.AFTER))
  private void grahambartleyGore$hideLostLimbs(
      final T entity,
      final float yaw,
      final float tickDelta,
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final CallbackInfo ci) {
    if (grahambartleyGore$partsOf != model) {
      grahambartleyGore$partsOf = model;
      grahambartleyGore$parts = HumanoidParts.of(model);
    }
    if (grahambartleyGore$parts.isEmpty()) {
      return;
    }
    ModelSkins.begin(entity, model);
    final BodyState body = Bodies.state(entity);
    if (!body.whole()) {
      LostLimbs.hide(grahambartleyGore$parts.get(), body, grahambartleyGore$changes);
    }
  }
}
