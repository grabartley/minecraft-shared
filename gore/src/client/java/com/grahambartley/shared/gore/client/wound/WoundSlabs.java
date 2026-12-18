package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.body.HumanoidParts;
import java.util.function.Function;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public final class WoundSlabs {

  private WoundSlabs() {}

  public static void draw(
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final LivingEntity entity,
      final HumanoidParts parts,
      final BakedGeoModel rig,
      final RigBody body,
      final Function<BodyPart, LimbFit> fit,
      final int light,
      final int overlay) {
    WoundedRigs.looks(entity)
        .forEach(
            (look, lost) -> {
              final RenderLayer layer = RenderLayer.getEntityCutoutNoCull(look.texture());
              for (final BodyPart part : lost) {
                body.part(part)
                    .flatMap(rigPart -> rig.getBone(rigPart.wound()))
                    .ifPresent(
                        wound -> {
                          matrices.push();
                          inRig(matrices, parts, part);
                          fit.apply(part).apply(matrices);
                          GeoCubes.draw(
                              matrices,
                              wound,
                              vertexConsumers.getBuffer(layer),
                              light,
                              overlay,
                              -1);
                          matrices.pop();
                        });
              }
            });
  }

  public static void inRig(
      final MatrixStack matrices, final HumanoidParts parts, final BodyPart part) {
    switch (VanillaAnchor.of(part)) {
      case BODY -> VanillaRigSpace.onPart(matrices, parts.body());
      case RIGHT_LEG -> VanillaRigSpace.besidePart(matrices, parts.limb(BodyPart.RIGHT_LEG));
      case LEFT_LEG -> VanillaRigSpace.besidePart(matrices, parts.limb(BodyPart.LEFT_LEG));
    }
  }

  public static void inModel(
      final MatrixStack matrices, final HumanoidParts parts, final BodyPart part) {
    switch (VanillaAnchor.of(part)) {
      case BODY -> VanillaRigSpace.alongPart(matrices, parts.body());
      case RIGHT_LEG -> VanillaRigSpace.withPart(matrices, parts.limb(BodyPart.RIGHT_LEG));
      case LEFT_LEG -> VanillaRigSpace.withPart(matrices, parts.limb(BodyPart.LEFT_LEG));
    }
  }
}
