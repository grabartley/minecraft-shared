package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.api.BodyPart;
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
    RigPasses.looks(entity)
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
    if (ridesOnBody(part)) {
      VanillaRigSpace.onPart(matrices, parts.body());
    } else {
      VanillaRigSpace.besidePart(matrices, parts.limb(part));
    }
  }

  public static void inModel(
      final MatrixStack matrices, final HumanoidParts parts, final BodyPart part) {
    if (ridesOnBody(part)) {
      VanillaRigSpace.alongPart(matrices, parts.body());
    } else {
      VanillaRigSpace.withPart(matrices, parts.limb(part));
    }
  }

  private static boolean ridesOnBody(final BodyPart part) {
    return switch (part) {
      case HEAD, RIGHT_ARM, LEFT_ARM -> true;
      case RIGHT_LEG, LEFT_LEG -> false;
    };
  }
}
