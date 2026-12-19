package com.grahambartley.shared.gametest;

import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.Direction;

final class Facing {

  private static final float QUARTER_TURN = 90.0F;

  private Facing() {}

  static float yawOf(Direction direction) {
    if (!direction.getAxis().isHorizontal()) {
      throw new IllegalArgumentException(
          "A player can only face a horizontal direction, not " + direction);
    }
    return direction.asRotation();
  }

  static float rotateYaw(float yaw, BlockRotation rotation) {
    return switch (rotation) {
      case NONE -> yaw;
      case CLOCKWISE_90 -> yaw + QUARTER_TURN;
      case CLOCKWISE_180 -> yaw + 2 * QUARTER_TURN;
      case COUNTERCLOCKWISE_90 -> yaw - QUARTER_TURN;
    };
  }
}
