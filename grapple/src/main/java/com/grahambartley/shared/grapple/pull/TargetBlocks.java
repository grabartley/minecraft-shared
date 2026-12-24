package com.grahambartley.shared.grapple.pull;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class TargetBlocks {

  private TargetBlocks() {}

  public static boolean canHold(final World world, final BlockPos pos) {
    if (!world.isInBuildLimit(pos)) {
      return false;
    }
    final BlockState state = world.getBlockState(pos);
    return !state.isAir()
        && !state.isReplaceable()
        && state.getFluidState().isEmpty()
        && !state.getCollisionShape(world, pos).isEmpty();
  }
}
