package com.grahambartley.shared.gore.client.wound;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtil;

public record GeoPiece(RigSource source, RigBody body, RigPart part, GeoBone bone, PieceShape shape)
    implements PieceModel {

  @Override
  public PieceScale scale() {
    return source.scale();
  }

  @Override
  public void draw(
      final MatrixStack stack,
      final VertexConsumerProvider consumers,
      final WoundLook look,
      final int light,
      final int colour) {
    walk(
        stack,
        consumers,
        bone,
        body,
        part,
        false,
        RenderLayer.getEntityTranslucent(source.texture()),
        RenderLayer.getEntityTranslucent(look.texture()),
        light,
        colour);
  }

  static void walk(
      final MatrixStack stack,
      final VertexConsumerProvider consumers,
      final GeoBone bone,
      final RigBody body,
      final RigPart part,
      final boolean inCut,
      final RenderLayer skin,
      final RenderLayer wound,
      final int light,
      final int colour) {
    if (body.anchor(bone.getName())) {
      return;
    }
    final boolean cutEnd = part.cutEnd(bone.getName(), inCut);
    stack.push();
    rest(stack, bone);
    if (!bone.getCubes().isEmpty()) {
      GeoCubes.draw(
          stack,
          bone,
          consumers.getBuffer(cutEnd ? wound : skin),
          light,
          OverlayTexture.DEFAULT_UV,
          colour);
    }
    for (final GeoBone child : bone.getChildBones()) {
      walk(stack, consumers, child, body, part, cutEnd, skin, wound, light, colour);
    }
    stack.pop();
  }

  private static void rest(final MatrixStack stack, final GeoBone bone) {
    final BoneSnapshot snapshot = bone.getInitialSnapshot();
    final float x = snapshot == null ? bone.getRotX() : snapshot.getRotX();
    final float y = snapshot == null ? bone.getRotY() : snapshot.getRotY();
    final float z = snapshot == null ? bone.getRotZ() : snapshot.getRotZ();
    if (x == 0.0F && y == 0.0F && z == 0.0F) {
      return;
    }
    RenderUtil.translateToPivotPoint(stack, bone);
    stack.multiply(RotationAxis.POSITIVE_Z.rotation(z));
    stack.multiply(RotationAxis.POSITIVE_Y.rotation(y));
    stack.multiply(RotationAxis.POSITIVE_X.rotation(x));
    RenderUtil.translateAwayFromPivotPoint(stack, bone);
  }
}
