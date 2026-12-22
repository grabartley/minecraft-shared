package com.grahambartley.shared.guns.fire;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

public abstract class UnseenBlock extends Block {

  protected UnseenBlock(final Settings settings) {
    super(settings);
  }

  public static boolean open(final BlockState state) {
    return state.getBlock() instanceof UnseenBlock && state.getFluidState().isEmpty();
  }

  @Override
  protected BlockRenderType getRenderType(final BlockState state) {
    return BlockRenderType.INVISIBLE;
  }

  @Override
  protected VoxelShape getOutlineShape(
      final BlockState state,
      final BlockView world,
      final BlockPos pos,
      final ShapeContext context) {
    return VoxelShapes.empty();
  }
}
