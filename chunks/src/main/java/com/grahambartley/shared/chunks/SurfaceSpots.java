package com.grahambartley.shared.chunks;

import java.util.Optional;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

public final class SurfaceSpots {

  private SurfaceSpots() {}

  public static Optional<BlockPos> standing(final ServerWorld world, final BlockPos column) {
    if (!world.isChunkLoaded(
        ChunkSectionPos.getSectionCoord(column.getX()),
        ChunkSectionPos.getSectionCoord(column.getZ()))) {
      return Optional.empty();
    }
    final BlockPos feet = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column);
    final BlockPos floor = feet.down();
    return world.getBlockState(floor).isSideSolidFullSquare(world, floor, Direction.UP)
            && world.getFluidState(floor).isEmpty()
            && world.getFluidState(feet).isEmpty()
            && world.isSkyVisible(feet)
        ? Optional.of(feet)
        : Optional.empty();
  }
}
