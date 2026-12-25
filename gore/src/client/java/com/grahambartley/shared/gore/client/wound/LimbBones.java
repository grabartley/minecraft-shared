package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.client.api.LimbModel;
import com.grahambartley.shared.gore.client.api.LimbPass;
import java.util.Optional;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

public final class LimbBones {

  private LimbBones() {}

  public static RenderLayer layer(final LimbModel model) {
    return RenderLayer.getEntityCutoutNoCull(model.texture());
  }

  public static Optional<GeoBone> bone(
      final LimbPass pass, final RigPart rig, final BodyPart part) {
    return bone(pass.model(), boneName(pass, rig, part));
  }

  static String boneName(final LimbPass pass, final RigPart rig, final BodyPart part) {
    return rig.limbBone(part) + pass.suffix();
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
        (rigBone.getPivotX() - limb.getPivotX()) / VanillaRigSpace.PIXEL,
        (rigBone.getPivotY() - limb.getPivotY()) / VanillaRigSpace.PIXEL,
        (rigBone.getPivotZ() - limb.getPivotZ()) / VanillaRigSpace.PIXEL);
    GeoCubes.draw(stack, limb, buffer, light, overlay, -1);
    stack.pop();
  }

  private static Optional<GeoBone> bone(final LimbModel limb, final String name) {
    final BakedGeoModel model = GeckoLibCache.getBakedModels().get(limb.geo());
    return model == null ? Optional.empty() : model.getBone(name);
  }
}
