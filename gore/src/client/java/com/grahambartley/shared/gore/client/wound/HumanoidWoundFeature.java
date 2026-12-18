package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.body.ModelSkins;
import java.util.List;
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

  static boolean drawn(final Set<BodyPart> missing, final boolean invisible) {
    return !missing.isEmpty() && !invisible;
  }

  static List<BodyPart> stumps(final Set<BodyPart> missing) {
    return missing.stream().filter(part -> part != BodyPart.HEAD).sorted().toList();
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
    if (!drawn(missing, entity.isInvisible())) {
      return;
    }
    final Identifier geo = PlayerRig.geo(false);
    final BakedGeoModel rig = GeckoLibCache.getBakedModels().get(geo);
    if (rig == null) {
      return;
    }
    final RigBody rigBody = RigBodies.of(geo);
    final int overlay = LivingEntityRenderer.getOverlay(entity, 0.0F);
    matrices.push();
    body.child(entity.isBaby()).ifPresent(child -> child.toBody(matrices));
    for (final ModelSkins.Skin skin : ModelSkins.of(entity, getTexture(entity))) {
      final VertexConsumer buffer =
          vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(skin.texture()));
      for (final BodyPart part : stumps(missing)) {
        matrices.push();
        WoundSlabs.inModel(matrices, body.parts(), part);
        body.stump(part).draw(matrices, buffer, light, overlay, skin.colour());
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
    matrices.pop();
  }
}
