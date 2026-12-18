package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.client.body.LostLimbs;
import com.grahambartley.shared.gore.client.body.PartChanges;
import com.grahambartley.shared.gore.client.wound.VanillaBody;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ArmorFeatureRenderer.class)
abstract class ArmorFeatureRendererMixin {

  @WrapMethod(method = "renderArmor")
  private void grahambartleyGore$showLostLimbsAgainAfterward(
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final LivingEntity entity,
      final EquipmentSlot slot,
      final int light,
      final BipedEntityModel<?> model,
      final Operation<Void> original,
      @Share("changes") final LocalRef<PartChanges> changes) {
    try {
      original.call(matrices, vertexConsumers, entity, slot, light, model);
    } finally {
      if (changes.get() != null) {
        changes.get().restore();
      }
    }
  }

  @WrapOperation(
      method = "renderArmor",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/entity/feature/ArmorFeatureRenderer;setVisible(Lnet/minecraft/client/render/entity/model/BipedEntityModel;Lnet/minecraft/entity/EquipmentSlot;)V"))
  private void grahambartleyGore$hideLostLimbs(
      final ArmorFeatureRenderer<?, ?, ?> renderer,
      final BipedEntityModel<?> model,
      final EquipmentSlot slot,
      final Operation<Void> original,
      @Local(argsOnly = true) final LivingEntity entity,
      @Share("changes") final LocalRef<PartChanges> changes) {
    original.call(renderer, model, slot);
    final BodyState body = Bodies.state(entity);
    if (body.whole()) {
      return;
    }
    VanillaBody.of(model)
        .ifPresent(
            vanilla -> {
              final PartChanges hidden = new PartChanges();
              changes.set(hidden);
              LostLimbs.hide(vanilla.parts(), body, hidden);
            });
  }
}
