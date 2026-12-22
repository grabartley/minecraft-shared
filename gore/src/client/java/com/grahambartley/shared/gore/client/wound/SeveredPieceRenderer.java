package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.client.api.PieceScale;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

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
      if (!life.over()) {
        draw(context.matrixStack(), context, piece, life, camera, delta);
      }
    }
  }

  private static void draw(
      final MatrixStack stack,
      final WorldRenderContext context,
      final SeveredPiece piece,
      final PieceLife life,
      final Vec3d camera,
      final float delta) {
    final PieceFlight from = piece.last();
    final PieceFlight to = piece.flight();
    final Vec3d at = from.pos().lerp(to.pos(), delta);
    final int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(at));
    final int colour = ColorHelper.Argb.withAlpha(MathHelper.floor(life.alpha() * 255.0F), -1);
    final PieceModel model = piece.model();
    stack.push();
    stack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
    stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - piece.yaw()));
    stack.multiply(
        RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.lerp(delta, from.pitch(), to.pitch())));
    stack.multiply(
        RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.lerp(delta, from.roll(), to.roll())));
    final PieceScale scale = model.scale().times(life.scale());
    stack.scale(scale.width(), scale.height(), scale.width());
    final PieceShape shape = model.shape();
    stack.translate(-shape.centre().x(), -shape.centre().y(), -shape.centre().z());
    model.draw(stack, context.consumers(), piece.look(), light, colour);
    stack.pop();
  }
}
