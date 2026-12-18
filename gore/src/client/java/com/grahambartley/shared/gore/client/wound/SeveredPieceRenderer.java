package com.grahambartley.shared.gore.client.wound;

import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtil;

public final class SeveredPieceRenderer {

  private SeveredPieceRenderer() {}

  static void render(final WorldRenderContext context) {
    if (SeveredPieces.pieces().isEmpty()
        || context.consumers() == null
        || context.matrixStack() == null) {
      return;
    }
    final float delta = context.tickCounter().getTickDelta(false);
    final Vec3d camera = context.camera().getPos();
    for (final SeveredPiece piece : SeveredPieces.pieces()) {
      final PieceLife life = piece.life();
      if (life.over()) {
        continue;
      }
      final BakedGeoModel model = GeckoLibCache.getBakedModels().get(piece.source().geo());
      final RigBody body = RigBodies.of(piece.source().geo());
      final Optional<RigPart> part = body.part(piece.part());
      if (model == null || part.isEmpty()) {
        continue;
      }
      model
          .getBone(part.get().bone())
          .ifPresent(
              bone ->
                  draw(
                      context.matrixStack(),
                      context.consumers(),
                      context,
                      piece,
                      life,
                      bone,
                      body,
                      part.get(),
                      camera,
                      delta));
    }
  }

  private static void draw(
      final MatrixStack stack,
      final VertexConsumerProvider consumers,
      final WorldRenderContext context,
      final SeveredPiece piece,
      final PieceLife life,
      final GeoBone bone,
      final RigBody body,
      final RigPart part,
      final Vec3d camera,
      final float delta) {
    final PieceFlight from = piece.last();
    final PieceFlight to = piece.flight();
    final Vec3d at = from.pos().lerp(to.pos(), delta);
    final int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(at));
    final int colour = ColorHelper.Argb.withAlpha(MathHelper.floor(life.alpha() * 255.0F), -1);
    final RenderLayer skin = RenderLayer.getEntityTranslucent(piece.source().texture());
    final RenderLayer wound = RenderLayer.getEntityTranslucent(piece.look().texture());
    stack.push();
    stack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
    stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - piece.yaw()));
    stack.multiply(
        RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.lerp(delta, from.pitch(), to.pitch())));
    stack.multiply(
        RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.lerp(delta, from.roll(), to.roll())));
    final PieceScale scale = piece.source().scale().times(life.scale());
    stack.scale(scale.width(), scale.height(), scale.width());
    stack.translate(
        -piece.shape().centre().x(), -piece.shape().centre().y(), -piece.shape().centre().z());
    walk(stack, consumers, bone, body, part, false, skin, wound, light, colour);
    stack.pop();
  }

  private static void walk(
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
