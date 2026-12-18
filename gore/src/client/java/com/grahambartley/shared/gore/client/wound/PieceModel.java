package com.grahambartley.shared.gore.client.wound;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;

public interface PieceModel {

  PieceShape shape();

  PieceScale scale();

  void draw(
      MatrixStack stack, VertexConsumerProvider consumers, WoundLook look, int light, int colour);
}
