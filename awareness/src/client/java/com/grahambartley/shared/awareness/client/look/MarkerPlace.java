package com.grahambartley.shared.awareness.client.look;

import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class MarkerPlace {

  private static final double HALF_BLOCK = 0.5;

  private MarkerPlace() {}

  public static Vec3d aboveHead(final Vec3d feet, final double height) {
    return feet.add(0.0, height + MarkerLook.HEAD_GAP, 0.0);
  }

  public static Vec3d inFrontOf(final BlockPos block, final Optional<Direction> facing) {
    return Vec3d.ofCenter(block)
        .add(
            Vec3d.of(facing.orElse(Direction.UP).getVector())
                .multiply(HALF_BLOCK + MarkerLook.HEAD_GAP));
  }

  public static Optional<Direction> facing(
      final Optional<Direction> facing, final Optional<Direction> horizontalFacing) {
    return facing.or(() -> horizontalFacing);
  }
}
