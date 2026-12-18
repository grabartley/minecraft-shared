package com.grahambartley.shared.gore.client.wound;

import java.util.Optional;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.object.GeoBone;

public record VanillaPiece(
    Identifier texture,
    LimbMesh mesh,
    PieceShape shape,
    PieceScale scale,
    RigBody rig,
    RigPart rigPart,
    Optional<GeoBone> cut,
    LimbFit fit)
    implements PieceModel {

  @Override
  public void draw(
      final MatrixStack stack,
      final VertexConsumerProvider consumers,
      final WoundLook look,
      final int light,
      final int colour) {
    final RenderLayer skin = RenderLayer.getEntityTranslucent(texture);
    mesh.draw(stack, consumers.getBuffer(skin), light, OverlayTexture.DEFAULT_UV, colour);
    cut.ifPresent(
        bone -> {
          stack.push();
          fit.apply(stack);
          GeoPiece.walk(
              stack,
              consumers,
              bone,
              rig,
              rigPart,
              true,
              skin,
              RenderLayer.getEntityTranslucent(look.texture()),
              light,
              colour);
          stack.pop();
        });
  }
}
