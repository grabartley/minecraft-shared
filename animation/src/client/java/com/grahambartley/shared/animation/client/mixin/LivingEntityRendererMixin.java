package com.grahambartley.shared.animation.client.mixin;

import com.grahambartley.shared.animation.client.play.ClientPlays;
import com.grahambartley.shared.animation.client.pose.BodyPoser;
import com.grahambartley.shared.animation.client.pose.LyingLook;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.CapeFeatureRenderer;
import net.minecraft.client.render.entity.feature.ElytraFeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.ShoulderParrotFeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {

  @WrapOperation(
      method =
          "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/entity/model/EntityModel;setAngles(Lnet/minecraft/entity/Entity;FFFFF)V"))
  private void gbAnimation$poseWithClips(
      final EntityModel<Entity> model,
      final Entity entity,
      final float limbAngle,
      final float limbDistance,
      final float animationProgress,
      final float headYaw,
      final float headPitch,
      final Operation<Void> original,
      final LivingEntity rendered,
      final float yaw,
      final float tickDelta) {
    original.call(model, entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);
    if (entity instanceof AbstractClientPlayerEntity player
        && (Object) model instanceof PlayerEntityModel<?> body) {
      BodyPoser.pose(body, ClientPlays.pose(player, tickDelta), LyingLook.of(player, tickDelta));
    }
  }

  @WrapOperation(
      method =
          "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/entity/feature/FeatureRenderer;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/Entity;FFFFFF)V"))
  private void gbAnimation$moveWithChest(
      final FeatureRenderer<Entity, EntityModel<Entity>> feature,
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final Entity entity,
      final float limbAngle,
      final float limbDistance,
      final float tickDelta,
      final float animationProgress,
      final float headYaw,
      final float headPitch,
      final Operation<Void> original) {
    final boolean worn =
        entity instanceof AbstractClientPlayerEntity && gbAnimation$onTheBack(feature);
    if (worn) {
      matrices.push();
      BodyPoser.moveWithChest(
          matrices,
          ClientPlays.pose((AbstractClientPlayerEntity) entity, tickDelta),
          LyingLook.of((AbstractClientPlayerEntity) entity, tickDelta),
          headYaw * MathHelper.RADIANS_PER_DEGREE);
    }
    original.call(
        feature,
        matrices,
        vertexConsumers,
        light,
        entity,
        limbAngle,
        limbDistance,
        tickDelta,
        animationProgress,
        headYaw,
        headPitch);
    if (worn) {
      matrices.pop();
    }
  }

  @Unique
  private static boolean gbAnimation$onTheBack(final Object feature) {
    return feature instanceof CapeFeatureRenderer
        || feature instanceof ElytraFeatureRenderer<?, ?>
        || feature instanceof ShoulderParrotFeatureRenderer<?>;
  }
}
