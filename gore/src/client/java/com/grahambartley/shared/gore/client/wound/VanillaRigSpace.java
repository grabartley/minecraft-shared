package com.grahambartley.shared.gore.client.wound;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.util.math.MatrixStack;

public final class VanillaRigSpace {

  static final float MODEL_DROP = 1.501F;
  static final float PIXEL = 16.0F;

  private VanillaRigSpace() {}

  public static void onPart(final MatrixStack stack, final ModelPart part) {
    alongPart(stack, part);
    toRig(stack);
  }

  public static void besidePart(final MatrixStack stack, final ModelPart part) {
    withPart(stack, part);
    toRig(stack);
  }

  public static void alongPart(final MatrixStack stack, final ModelPart part) {
    part.rotate(stack);
    stack.translate(-part.pivotX / PIXEL, -part.pivotY / PIXEL, -part.pivotZ / PIXEL);
  }

  public static void withPart(final MatrixStack stack, final ModelPart part) {
    final ModelTransform rest = part.getDefaultTransform();
    stack.translate(
        (part.pivotX - rest.pivotX) / PIXEL,
        (part.pivotY - rest.pivotY) / PIXEL,
        (part.pivotZ - rest.pivotZ) / PIXEL);
  }

  private static void toRig(final MatrixStack stack) {
    stack.translate(0.0F, MODEL_DROP, 0.0F);
    stack.scale(-1.0F, -1.0F, 1.0F);
  }
}
