package com.grahambartley.shared.gore.client.wound;

import java.util.Optional;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

public record LimbModel(Identifier geo, Identifier texture) {

  static final float PIXEL = 16.0F;

  public RenderLayer layer() {
    return RenderLayer.getEntityCutoutNoCull(texture);
  }

  public Optional<GeoBone> bone(final String name) {
    final BakedGeoModel model = GeckoLibCache.getBakedModels().get(geo);
    return model == null ? Optional.empty() : model.getBone(name);
  }

  public static void drawAt(
      final MatrixStack stack,
      final GeoBone rigBone,
      final GeoBone limb,
      final VertexConsumer buffer,
      final int light,
      final int overlay) {
    stack.push();
    stack.translate(
        (rigBone.getPivotX() - limb.getPivotX()) / PIXEL,
        (rigBone.getPivotY() - limb.getPivotY()) / PIXEL,
        (rigBone.getPivotZ() - limb.getPivotZ()) / PIXEL);
    GeoCubes.draw(stack, limb, buffer, light, overlay, -1);
    stack.pop();
  }
}
