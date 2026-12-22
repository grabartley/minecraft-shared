package com.grahambartley.shared.chunks;

import java.util.Optional;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

public final class SurfaceSpots {

  private SurfaceSpots() {}

  public static Optional<BlockPos> surface(final ServerWorld world, final BlockPos column) {
    final WorldChunk ready =
        world
            .getChunkManager()
            .getWorldChunk(
                ChunkSectionPos.getSectionCoord(column.getX()),
                ChunkSectionPos.getSectionCoord(column.getZ()));
    return ready == null
        ? Optional.empty()
        : Optional.of(world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column));
  }

  public static Optional<BlockPos> standing(final ServerWorld world, final BlockPos column) {
    return surface(world, column).filter(feet -> isOpenGround(world, feet));
  }

  private static boolean isOpenGround(final ServerWorld world, final BlockPos feet) {
    final BlockPos floor = feet.down();
    return world.getBlockState(floor).isSideSolidFullSquare(world, floor, Direction.UP)
        && world.getFluidState(floor).isEmpty()
        && world.getFluidState(feet).isEmpty()
        && world.isSkyVisible(feet);
  }
}
