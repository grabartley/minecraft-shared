package com.grahambartley.shared.guns.fire;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class MuzzleFlashBlock extends Block {

  public static final MapCodec<MuzzleFlashBlock> CODEC = createCodec(MuzzleFlashBlock::new);
  public static final int LIT_TICKS = 2;

  public MuzzleFlashBlock(final Settings settings) {
    super(settings);
  }

  public static void flash(final World world, final BlockPos pos) {
    final BlockState there = world.getBlockState(pos);
    if (world.isClient() || !(there.isAir() || there.isOf(GunBlocks.MUZZLE_FLASH))) {
      return;
    }
    world.setBlockState(pos, GunBlocks.MUZZLE_FLASH.getDefaultState(), Block.NOTIFY_LISTENERS);
    world.scheduleBlockTick(pos, GunBlocks.MUZZLE_FLASH, LIT_TICKS);
  }

  @Override
  protected MapCodec<? extends Block> getCodec() {
    return CODEC;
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

  @Override
  protected void scheduledTick(
      final BlockState state, final ServerWorld world, final BlockPos pos, final Random random) {
    world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
  }
}
