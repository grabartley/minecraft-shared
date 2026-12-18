package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.client.body.LostLimbs;
import com.grahambartley.shared.gore.client.body.ModelSkins;
import com.grahambartley.shared.gore.client.body.PartChanges;
import com.grahambartley.shared.gore.client.wound.VanillaBody;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Optional;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(FeatureRenderer.class)
abstract class FeatureRendererMixin {

  @WrapMethod(method = "renderModel")
  private static <T extends LivingEntity> void grahambartleyGore$hideLostLimbsOnLayers(
      final EntityModel<T> model,
      final Identifier texture,
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final T entity,
      final int color,
      final Operation<Void> original) {
    ModelSkins.add(entity, model, texture, color);
    final BodyState body = Bodies.state(entity);
    final Optional<VanillaBody> vanilla = body.whole() ? Optional.empty() : VanillaBody.of(model);
    if (vanilla.isEmpty()) {
      original.call(model, texture, matrices, vertexConsumers, light, entity, color);
      return;
    }
    final PartChanges changes = new PartChanges();
    LostLimbs.hide(vanilla.get().parts(), body, changes);
    try {
      original.call(model, texture, matrices, vertexConsumers, light, entity, color);
    } finally {
      changes.restore();
    }
  }
}
