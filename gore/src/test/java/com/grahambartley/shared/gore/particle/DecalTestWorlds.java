package com.grahambartley.shared.gore.particle;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

final class DecalTestWorlds {

  static final BlockPos BLOCK = new BlockPos(4, 63, 9);

  private DecalTestWorlds() {}

  static BlockView ledge(final int width) {
    final Map<BlockPos, BlockState> blocks = new HashMap<>();
    for (int i = 0; i < width; i++) {
      blocks.put(BLOCK.east(i), Blocks.STONE.getDefaultState());
    }
    return worldOf(blocks);
  }

  static BlockView worldOf(final Map<BlockPos, BlockState> blocks) {
    return new BlockView() {
      @Override
      public BlockEntity getBlockEntity(final BlockPos pos) {
        return null;
      }

      @Override
      public BlockState getBlockState(final BlockPos pos) {
        return blocks.getOrDefault(pos, Blocks.AIR.getDefaultState());
      }

      @Override
      public FluidState getFluidState(final BlockPos pos) {
        return getBlockState(pos).getFluidState();
      }

      @Override
      public int getHeight() {
        return 384;
      }

      @Override
      public int getBottomY() {
        return -64;
      }
    };
  }
}
