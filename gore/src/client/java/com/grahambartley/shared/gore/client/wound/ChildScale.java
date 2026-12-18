package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import net.minecraft.client.util.math.MatrixStack;

public record ChildScale(float head, float body, float bodyDrop) {

  static final float HEAD_SHARE = 1.5F;

  public static ChildScale of(
      final boolean headScaled,
      final float invertedHeadScale,
      final float invertedBodyScale,
      final float bodyYOffset) {
    return new ChildScale(
        headScaled ? HEAD_SHARE / invertedHeadScale : 1.0F,
        1.0F / invertedBodyScale,
        bodyYOffset / VanillaRigSpace.PIXEL);
  }

  public float of(final BodyPart part) {
    return part == BodyPart.HEAD ? head : body;
  }

  public void toBody(final MatrixStack stack) {
    stack.scale(body, body, body);
    stack.translate(0.0F, bodyDrop, 0.0F);
  }
}
