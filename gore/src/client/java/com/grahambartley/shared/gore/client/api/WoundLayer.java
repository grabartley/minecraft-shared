package com.grahambartley.shared.gore.client.api;

import com.grahambartley.shared.gore.client.wound.RigPasses;
import java.util.function.Supplier;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public final class WoundLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {

  private final Supplier<LivingEntity> body;

  public WoundLayer(final GeoRenderer<T> renderer, final Supplier<LivingEntity> body) {
    super(renderer);
    this.body = body;
  }

  @Override
  public void render(
      final MatrixStack poseStack,
      final T animatable,
      final BakedGeoModel bakedModel,
      final RenderLayer renderType,
      final VertexConsumerProvider bufferSource,
      final VertexConsumer buffer,
      final float partialTick,
      final int packedLight,
      final int packedOverlay) {
    final LivingEntity entity = body.get();
    if (entity == null || entity.isInvisible()) {
      return;
    }
    RigPasses.looks(entity)
        .forEach(
            (look, parts) -> {
              final RenderLayer layer = RenderLayer.getEntityCutoutNoCull(look.texture());
              RigPasses.inWoundPass(
                  parts,
                  () ->
                      getRenderer()
                          .reRender(
                              bakedModel,
                              poseStack,
                              bufferSource,
                              animatable,
                              layer,
                              bufferSource.getBuffer(layer),
                              partialTick,
                              packedLight,
                              packedOverlay,
                              -1));
            });
  }
}
