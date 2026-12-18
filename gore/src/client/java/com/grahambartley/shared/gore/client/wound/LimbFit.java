package com.grahambartley.shared.gore.client.wound;

import net.minecraft.client.util.math.MatrixStack;
import org.joml.Vector3f;

public record LimbFit(float scaleX, float scaleZ, float shiftX, float shiftZ) {

  public static final LimbFit NONE = new LimbFit(1.0F, 1.0F, 0.0F, 0.0F);

  public static LimbFit of(final LimbMesh.Bounds from, final LimbMesh.Bounds to) {
    final float fromWidth = from.max().x() - from.min().x();
    final float fromDepth = from.max().z() - from.min().z();
    if (fromWidth <= 0.0F || fromDepth <= 0.0F) {
      return NONE;
    }
    final float scaleX = (to.max().x() - to.min().x()) / fromWidth;
    final float scaleZ = (to.max().z() - to.min().z()) / fromDepth;
    return new LimbFit(
        scaleX,
        scaleZ,
        to.centre().x() - from.centre().x() * scaleX,
        to.centre().z() - from.centre().z() * scaleZ);
  }

  public Vector3f map(final Vector3f point) {
    return new Vector3f(point.x() * scaleX + shiftX, point.y(), point.z() * scaleZ + shiftZ);
  }

  public void apply(final MatrixStack stack) {
    stack.translate(shiftX, 0.0F, shiftZ);
    stack.scale(scaleX, 1.0F, scaleZ);
  }
}
