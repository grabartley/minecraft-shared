package com.grahambartley.shared.grapple.pull;

import net.minecraft.util.math.Vec3d;

public record PullAnswer(Vec3d lastSeenAt, int ticks, boolean seen) {

  private static final double STILL = 1.0e-4;

  public static PullAnswer awaitedFrom(final Vec3d feet) {
    return new PullAnswer(feet, 0, false);
  }

  public PullAnswer at(final Vec3d feet) {
    return seen ? this : new PullAnswer(feet, ticks + 1, isPulled(feet.subtract(lastSeenAt)));
  }

  private static boolean isPulled(final Vec3d moved) {
    return moved.getY() > STILL || moved.horizontalLength() > STILL;
  }
}
