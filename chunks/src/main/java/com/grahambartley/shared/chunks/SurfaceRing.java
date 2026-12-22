package com.grahambartley.shared.chunks;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

public record SurfaceRing(double nearest, double farthest) {

  private static final double LEAST_WIDTH = 1.0;

  public SurfaceRing {
    if (!(nearest >= 0.0 && farthest - nearest >= LEAST_WIDTH && Double.isFinite(farthest))) {
      throw new IllegalArgumentException(
          "A ring starts at 0 or more and is at least 1 block wide, not "
              + nearest
              + " to "
              + farthest);
    }
  }

  public BlockPos column(final BlockPos centre, final Random random) {
    BlockPos column = draw(centre, random);
    while (!holds(centre, column)) {
      column = draw(centre, random);
    }
    return column;
  }

  private BlockPos draw(final BlockPos centre, final Random random) {
    final double angle = random.nextDouble() * MathHelper.TAU;
    final double reach = MathHelper.lerp(random.nextDouble(), nearest, farthest);
    return centre.add(
        (int) Math.round(Math.cos(angle) * reach), 0, (int) Math.round(Math.sin(angle) * reach));
  }

  public boolean holds(final BlockPos centre, final BlockPos column) {
    final double away =
        Math.hypot(column.getX() - centre.getX(), (double) column.getZ() - centre.getZ());
    return away >= nearest && away <= farthest;
  }
}
