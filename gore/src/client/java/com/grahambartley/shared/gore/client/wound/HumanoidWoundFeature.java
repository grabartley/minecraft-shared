package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.body.ModelSkins;
import java.util.ArrayList;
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
    final List<ModelSkins.Skin> skins = new ArrayList<>();
    skins.add(new ModelSkins.Skin(getTexture(entity), -1));
    skins.addAll(ModelSkins.of(entity));
    for (final ModelSkins.Skin skin : skins) {
      final VertexConsumer buffer =
          vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(skin.texture()));
      for (final BodyPart part : missing) {
        if (part != BodyPart.HEAD) {
          matrices.push();
          WoundSlabs.inModel(matrices, body.parts(), part);
          body.stump(part).draw(matrices, buffer, light, overlay, skin.colour());
          matrices.pop();
        }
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
