package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.client.api.LimbPass;
import com.grahambartley.shared.gore.client.api.WoundedRigs;
import com.grahambartley.shared.gore.client.body.PlayerSkin;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;

public final class PlayerLimbFeature
    extends FeatureRenderer<
        AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {

  public PlayerLimbFeature(
      final FeatureRendererContext<
              AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>>
          context) {
    super(context);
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
    if (player.isInvisible()) {
      return;
    }
    final int overlay = LivingEntityRenderer.getOverlay(player, 0.0F);
    for (final LimbPass pass : WoundedRigs.limbs(player)) {
      for (final BodyPart part : pass.parts()) {
        draw(matrices, vertexConsumers, player, pass, part, limb(part), light, overlay);
      }
    }
  }

  public static void draw(
      final MatrixStack matrices,
      final VertexConsumerProvider vertexConsumers,
      final AbstractClientPlayerEntity player,
      final LimbPass pass,
      final BodyPart part,
      final ModelPart limb,
      final int light,
      final int overlay) {
    final boolean slim = PlayerSkin.slim(player);
    RigBodies.of(PlayerRig.geo(slim))
        .part(part)
        .flatMap(rig -> LimbBones.bone(pass, rig, part))
        .ifPresent(
            bone -> {
              matrices.push();
              VanillaRigSpace.onPart(matrices, limb);
              GeoCubes.draw(
                  matrices,
                  bone,
                  vertexConsumers.getBuffer(LimbBones.layer(pass.model())),
                  light,
                  overlay,
                  -1);
              matrices.pop();
            });
  }

  private ModelPart limb(final BodyPart part) {
    final PlayerEntityModel<AbstractClientPlayerEntity> model = getContextModel();
    return switch (part) {
      case RIGHT_ARM -> model.rightArm;
      case LEFT_ARM -> model.leftArm;
      case RIGHT_LEG -> model.rightLeg;
      case LEFT_LEG -> model.leftLeg;
      case HEAD -> model.head;
    };
  }
}
