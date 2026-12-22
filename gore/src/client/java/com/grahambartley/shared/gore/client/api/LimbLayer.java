package com.grahambartley.shared.gore.client.api;

import com.grahambartley.shared.gore.client.wound.LimbBones;
import com.grahambartley.shared.gore.client.wound.RigPasses;
import java.util.List;
import java.util.function.Function;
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

public final class LimbLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {

  private final Supplier<LivingEntity> body;
  private final Function<LivingEntity, List<LimbPass>> passes;

  public LimbLayer(
      final GeoRenderer<T> renderer,
      final Supplier<LivingEntity> body,
      final Function<LivingEntity, List<LimbPass>> passes) {
    super(renderer);
    this.body = body;
    this.passes = passes;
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
    for (final LimbPass pass : passes.apply(entity)) {
      final RenderLayer layer = LimbBones.layer(pass.model());
      RigPasses.inLimbPass(
          pass,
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
    }
  }
}
