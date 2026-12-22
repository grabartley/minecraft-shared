package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.client.api.PieceScale;
import com.grahambartley.shared.gore.client.api.WoundLook;
import com.grahambartley.shared.gore.client.body.ModelSkins;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.ColorHelper;
import software.bernie.geckolib.cache.object.GeoBone;

public record VanillaPiece(
    List<ModelSkins.Skin> skins,
    LimbMesh mesh,
    PieceShape shape,
    PieceScale scale,
    RigBody rig,
    RigPart rigPart,
    Optional<GeoBone> cut,
    LimbFit fit)
    implements PieceModel {

  public VanillaPiece {
    skins = List.copyOf(skins);
  }

  @Override
  public void draw(
      final MatrixStack stack,
      final VertexConsumerProvider consumers,
      final WoundLook look,
      final int light,
      final int colour) {
    for (final ModelSkins.Skin layer : skins) {
      mesh.draw(
          stack,
          consumers.getBuffer(RenderLayer.getEntityTranslucent(layer.texture())),
          light,
          OverlayTexture.DEFAULT_UV,
          ColorHelper.Argb.mixColor(colour, layer.colour()));
    }
    cut.ifPresent(
        bone -> {
          stack.push();
          fit.apply(stack);
          GeoPiece.walk(
              stack,
              bone,
              rig,
              rigPart,
              true,
              GeoPiece.cubes(
                  consumers,
                  RenderLayer.getEntityTranslucent(skins.getFirst().texture()),
                  RenderLayer.getEntityTranslucent(look.texture()),
                  light,
                  colour));
          stack.pop();
        });
  }
}
