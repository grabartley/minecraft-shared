package com.grahambartley.shared.guns.effect;

import com.grahambartley.shared.guns.fire.GunBlocks;
import com.grahambartley.shared.guns.fire.UnseenBlock;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidDrainable;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;

public class GunLightBlock extends UnseenBlock implements FluidDrainable {

  public static final MapCodec<GunLightBlock> CODEC = createCodec(GunLightBlock::new);
  public static final IntProperty LEVEL = Properties.LEVEL_15;
  public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;

  static final int CHECK_TICKS = 20;
  static final int QUIETLY = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

  public GunLightBlock(final Settings settings) {
    super(settings);
    setDefaultState(getStateManager().getDefaultState().with(LEVEL, 15).with(WATERLOGGED, false));
  }

  static boolean fits(final ServerWorld world, final BlockPos pos) {
    if (world.isOutOfHeightLimit(pos) || !world.isChunkLoaded(pos)) {
      return false;
    }
    final BlockState there = world.getBlockState(pos);
    return there.isAir() || there.isOf(GunBlocks.GUN_LIGHT) || stillWater(there);
  }

  static void light(final ServerWorld world, final BlockPos pos, final int level) {
    if (!fits(world, pos)) {
      return;
    }
    final BlockState there = world.getBlockState(pos);
    final BlockState lit =
        GunBlocks.GUN_LIGHT
            .getDefaultState()
            .with(LEVEL, level)
            .with(WATERLOGGED, there.getFluidState().isOf(Fluids.WATER));
    if (!there.equals(lit)) {
      world.setBlockState(pos, lit, QUIETLY);
    }
    if (!there.isOf(GunBlocks.GUN_LIGHT)) {
      world.scheduleBlockTick(pos, GunBlocks.GUN_LIGHT, CHECK_TICKS);
    }
  }

  static void douse(final ServerWorld world, final BlockPos pos) {
    if (!world.isChunkLoaded(pos)) {
      return;
    }
    final BlockState there = world.getBlockState(pos);
    if (there.isOf(GunBlocks.GUN_LIGHT)) {
      world.setBlockState(
          pos, (there.get(WATERLOGGED) ? Blocks.WATER : Blocks.AIR).getDefaultState(), QUIETLY);
    }
  }

  private static boolean stillWater(final BlockState state) {
    return state.isOf(Blocks.WATER) && state.getFluidState().isStill();
  }

  @Override
  protected MapCodec<? extends Block> getCodec() {
    return CODEC;
  }

  @Override
  protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
    builder.add(LEVEL, WATERLOGGED);
  }

  @Override
  protected FluidState getFluidState(final BlockState state) {
    return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
  }

  @Override
  protected BlockState getStateForNeighborUpdate(
      final BlockState state,
      final Direction direction,
      final BlockState neighbour,
      final WorldAccess world,
      final BlockPos pos,
      final BlockPos neighbourPos) {
    if (state.get(WATERLOGGED)) {
      world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
    }
    return super.getStateForNeighborUpdate(state, direction, neighbour, world, pos, neighbourPos);
  }

  @Override
  public ItemStack tryDrainFluid(
      @Nullable final PlayerEntity player,
      final WorldAccess world,
      final BlockPos pos,
      final BlockState state) {
    if (!state.get(WATERLOGGED)) {
      return ItemStack.EMPTY;
    }
    world.setBlockState(pos, state.with(WATERLOGGED, false), Block.NOTIFY_ALL);
    return new ItemStack(Items.WATER_BUCKET);
  }

  @Override
  public Optional<SoundEvent> getBucketFillSound() {
    return Fluids.WATER.getBucketFillSound();
  }

  @Override
  protected void scheduledTick(
      final BlockState state, final ServerWorld world, final BlockPos pos, final Random random) {
    if (GunLights.keeps(world, pos)) {
      world.scheduleBlockTick(pos, this, CHECK_TICKS);
    } else {
      douse(world, pos);
    }
  }
}
