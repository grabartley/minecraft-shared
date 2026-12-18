package com.grahambartley.shared.gore.client.body;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;

public enum CrossedHold {
  CROSSED,
  RIGHT_HAND,
  LEFT_HAND,
  NONE;

  public static CrossedHold of(final BodyState body, final boolean witch, final boolean potion) {
    if (witch && potion) {
      return body.missing(BodyPart.HEAD) ? NONE : CROSSED;
    }
    final boolean right = !body.missing(BodyPart.RIGHT_ARM);
    final boolean left = !body.missing(BodyPart.LEFT_ARM);
    if (right && left) {
      return CROSSED;
    }
    if (right) {
      return RIGHT_HAND;
    }
    return left ? LEFT_HAND : NONE;
  }
}
