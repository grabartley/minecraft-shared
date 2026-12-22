package com.grahambartley.shared.chunks;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

public record SurfaceRing(double nearest, double farthest) {

  public SurfaceRing {
    if (!(nearest >= 0.0 && farthest >= nearest && Double.isFinite(farthest))) {
      throw new IllegalArgumentException(
          "A ring needs 0 <= nearest <= farthest, not " + nearest + " and " + farthest);
    }
  }

  public BlockPos column(final BlockPos centre, final Random random) {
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
