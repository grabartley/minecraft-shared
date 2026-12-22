package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.client.api.PieceScale;
import com.grahambartley.shared.gore.client.api.WoundLook;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtil;

public record GeoPiece(RigSource source, RigBody body, RigPart part, GeoBone bone, PieceShape shape)
    implements PieceModel {

  @FunctionalInterface
  interface BoneDraw {
    void draw(MatrixStack stack, GeoBone bone, boolean cutEnd);
  }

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
        bone,
        body,
        part,
        false,
        cubes(
            consumers,
            RenderLayer.getEntityTranslucent(source.texture()),
            RenderLayer.getEntityTranslucent(look.texture()),
            light,
            colour));
  }

  static BoneDraw cubes(
      final VertexConsumerProvider consumers,
      final RenderLayer skin,
      final RenderLayer wound,
      final int light,
      final int colour) {
    return (stack, bone, cutEnd) ->
        GeoCubes.draw(
            stack,
            bone,
            consumers.getBuffer(cutEnd ? wound : skin),
            light,
            OverlayTexture.DEFAULT_UV,
            colour);
  }

  static void walk(
      final MatrixStack stack,
      final GeoBone bone,
      final RigBody body,
      final RigPart part,
      final boolean inCut,
      final BoneDraw draw) {
    if (body.anchor(bone.getName())) {
      return;
    }
    final boolean cutEnd = part.cutEnd(bone.getName(), inCut);
    stack.push();
    rest(stack, bone);
    if (!bone.getCubes().isEmpty()) {
      draw.draw(stack, bone, cutEnd);
    }
    for (final GeoBone child : bone.getChildBones()) {
      walk(stack, child, body, part, cutEnd, draw);
    }
    stack.pop();
  }

  static Vector3f restRotation(final GeoBone bone) {
    final BoneSnapshot snapshot = bone.getInitialSnapshot();
    return snapshot == null
        ? new Vector3f(bone.getRotX(), bone.getRotY(), bone.getRotZ())
        : new Vector3f(snapshot.getRotX(), snapshot.getRotY(), snapshot.getRotZ());
  }

  private static void rest(final MatrixStack stack, final GeoBone bone) {
    final Vector3f rotation = restRotation(bone);
    if (rotation.x() == 0.0F && rotation.y() == 0.0F && rotation.z() == 0.0F) {
      return;
    }
    RenderUtil.translateToPivotPoint(stack, bone);
    stack.multiply(RotationAxis.POSITIVE_Z.rotation(rotation.z()));
    stack.multiply(RotationAxis.POSITIVE_Y.rotation(rotation.y()));
    stack.multiply(RotationAxis.POSITIVE_X.rotation(rotation.x()));
    RenderUtil.translateAwayFromPivotPoint(stack, bone);
  }
}
