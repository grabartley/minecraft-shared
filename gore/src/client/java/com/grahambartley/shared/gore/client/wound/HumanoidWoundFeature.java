package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.Set;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public final class HumanoidWoundFeature<T extends LivingEntity, M extends EntityModel<T>>
    extends FeatureRenderer<T, M> {

  private final VanillaBody body;

  public HumanoidWoundFeature(final FeatureRendererContext<T, M> context, final VanillaBody body) {
    super(context);
    this.body = body;
  }

  @Override
  public void render(
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final T entity,
      final float limbAngle,
      final float limbDistance,
      final float tickDelta,
      final float animationProgress,
      final float headYaw,
      final float headPitch) {
    final Set<BodyPart> missing = WoundedRigs.missing(entity);
    if (missing.isEmpty() || entity.isInvisible()) {
      return;
    }
    final Identifier geo = PlayerRig.geo(false);
    final BakedGeoModel rig = GeckoLibCache.getBakedModels().get(geo);
    if (rig == null) {
      return;
    }
    final RigBody rigBody = RigBodies.of(geo);
    final int overlay = LivingEntityRenderer.getOverlay(entity, 0.0F);
    final VertexConsumer skin =
        vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(getTexture(entity)));
    for (final BodyPart part : missing) {
      if (part != BodyPart.HEAD) {
        matrices.push();
        WoundSlabs.inModel(matrices, body.parts(), part);
        body.stump(part).draw(matrices, skin, light, overlay, -1);
        matrices.pop();
      }
    }
    WoundSlabs.draw(
        matrices,
        vertexConsumers,
        entity,
        body.parts(),
        rig,
        rigBody,
        part -> body.fit(part),
        light,
        overlay);
  }
}
