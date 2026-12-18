package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.body.HumanoidParts;
import com.grahambartley.shared.gore.client.body.PlayerSkin;
import java.util.Set;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public final class PlayerWoundFeature
    extends FeatureRenderer<
        AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {

  private final HumanoidParts parts;

  public PlayerWoundFeature(
      final FeatureRendererContext<
              AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>>
          context) {
    super(context);
    this.parts = HumanoidParts.biped(context.getModel());
  }

  @Override
  public void render(
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final int light,
      final AbstractClientPlayerEntity player,
      final float limbAngle,
      final float limbDistance,
      final float tickDelta,
      final float animationProgress,
      final float headYaw,
      final float headPitch) {
    final Set<BodyPart> missing = WoundedRigs.missing(player);
    if (missing.isEmpty() || player.isInvisible()) {
      return;
    }
    final Identifier geo = PlayerRig.geo(PlayerSkin.slim(player));
    final BakedGeoModel model = GeckoLibCache.getBakedModels().get(geo);
    if (model == null) {
      return;
    }
    final RigBody body = RigBodies.of(geo);
    final int overlay = LivingEntityRenderer.getOverlay(player, 0.0F);
    final RenderLayer skinLayer =
        RenderLayer.getEntityTranslucent(player.getSkinTextures().texture());
    for (final BodyPart part : missing) {
      body.part(part)
          .flatMap(RigPart::stump)
          .flatMap(model::getBone)
          .ifPresent(
              stump -> {
                matrices.push();
                WoundSlabs.inRig(matrices, parts, part);
                GeoCubes.draw(
                    matrices, stump, vertexConsumers.getBuffer(skinLayer), light, overlay, -1);
                matrices.pop();
              });
    }
    WoundSlabs.draw(
        matrices,
        vertexConsumers,
        player,
        parts,
        model,
        body,
        part -> LimbFit.NONE,
        light,
        overlay);
  }
}
