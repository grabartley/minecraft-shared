package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.client.body.CrawlTilt;
import com.grahambartley.shared.gore.client.body.LostLimbs;
import com.grahambartley.shared.gore.client.body.ModelSkins;
import com.grahambartley.shared.gore.client.body.PartChanges;
import com.grahambartley.shared.gore.client.wound.VanillaBody;
import com.grahambartley.shared.gore.limb.CrawlRules;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {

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
      final Operation<Void> original,
      @Share("changes") final LocalRef<PartChanges> changes) {
    try {
      original.call(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    } finally {
      if (changes.get() != null) {
        changes.get().restore();
      }
    }
  }

  @Inject(
      method =
          "setupTransforms(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/util/math/MatrixStack;FFFF)V",
      at = @At("TAIL"))
  private void grahambartleyGore$layCrawlersFlat(
      final T entity,
      final MatrixStack matrices,
      final float animationProgress,
      final float bodyYaw,
      final float tickDelta,
      final float scale,
      final CallbackInfo ci) {
    if (CrawlTilt.tilts(
        entity instanceof PlayerEntity,
        CrawlRules.legless(Bodies.state(entity)),
        entity.getPose(),
        entity.isSwimming())) {
      final float size = entity.getScaleFactor();
      matrices.multiply(
          RotationAxis.POSITIVE_X.rotationDegrees(
              CrawlTilt.degrees(entity.isTouchingWater(), entity.getPitch(tickDelta))));
      matrices.translate(0.0F, CrawlTilt.lowY(size), CrawlTilt.lowZ(size));
    }
  }

  @WrapOperation(
      method =
          "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/entity/model/EntityModel;setAngles(Lnet/minecraft/entity/Entity;FFFFF)V"))
  private void grahambartleyGore$hideLostLimbs(
      final EntityModel<Entity> model,
      final Entity posed,
      final float limbAngle,
      final float limbDistance,
      final float animationProgress,
      final float headYaw,
      final float headPitch,
      final Operation<Void> original,
      @Local(argsOnly = true) final LivingEntity entity,
      @Share("changes") final LocalRef<PartChanges> changes) {
    original.call(model, posed, limbAngle, limbDistance, animationProgress, headYaw, headPitch);
    VanillaBody.of(model)
        .ifPresent(
            vanilla -> {
              ModelSkins.begin(entity, model);
              final BodyState body = Bodies.state(entity);
              if (!body.whole()) {
                final PartChanges hidden = new PartChanges();
                changes.set(hidden);
                LostLimbs.hide(vanilla.parts(), body, hidden);
              }
            });
  }
}
