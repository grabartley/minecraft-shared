package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.client.body.CrossedHold;
import com.grahambartley.shared.gore.client.wound.VanillaBody;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.VillagerHeldItemFeatureRenderer;
import net.minecraft.client.render.entity.feature.WitchHeldItemFeatureRenderer;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VillagerHeldItemFeatureRenderer.class)
abstract class VillagerHeldItemFeatureRendererMixin {

  @Shadow @Final private HeldItemRenderer heldItemRenderer;

  @Inject(
      method =
          "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V",
      at = @At("HEAD"),
      cancellable = true)
  private void grahambartleyGore$holdWithWhatIsLeft(
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final LivingEntity entity,
      final float limbAngle,
      final float limbDistance,
      final float tickDelta,
      final float animationProgress,
      final float headYaw,
      final float headPitch,
      final CallbackInfo ci) {
    final BodyState body = Bodies.state(entity);
    if (body.whole()) {
      return;
    }
    final ItemStack stack = entity.getEquippedStack(EquipmentSlot.MAINHAND);
    final boolean atMouth =
        (Object) this instanceof WitchHeldItemFeatureRenderer<?> && stack.isOf(Items.POTION);
    switch (CrossedHold.of(body, atMouth)) {
      case CROSSED -> {}
      case NONE -> ci.cancel();
      case RIGHT_HAND -> {
        ci.cancel();
        grahambartleyGore$inHand(
            BodyPart.RIGHT_ARM, entity, stack, matrices, vertexConsumers, light);
      }
      case LEFT_HAND -> {
        ci.cancel();
        grahambartleyGore$inHand(
            BodyPart.LEFT_ARM, entity, stack, matrices, vertexConsumers, light);
      }
    }
  }

  @Unique
  private void grahambartleyGore$inHand(
      final BodyPart arm,
      final LivingEntity entity,
      final ItemStack stack,
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light) {
    if (stack.isEmpty()) {
      return;
    }
    VanillaBody.of(((FeatureRenderer<?, ?>) (Object) this).getContextModel())
        .ifPresent(
            body -> {
              final ModelPart hand = body.parts().limb(arm);
              final boolean left = arm == BodyPart.LEFT_ARM;
              matrices.push();
              hand.rotate(matrices);
              matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90.0F));
              matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F));
              matrices.translate((left ? -1.0F : 1.0F) / 16.0F, 0.125F, -0.625F);
              heldItemRenderer.renderItem(
                  entity,
                  stack,
                  left
                      ? ModelTransformationMode.THIRD_PERSON_LEFT_HAND
                      : ModelTransformationMode.THIRD_PERSON_RIGHT_HAND,
                  left,
                  matrices,
                  vertexConsumers,
                  light);
              matrices.pop();
            });
  }
}
