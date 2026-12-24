package com.grahambartley.shared.testserver.menus;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

final class BenchBlock extends Block {

  BenchBlock(final Settings settings) {
    super(settings);
  }

  @Override
  protected ActionResult onUse(
      final BlockState state,
      final World world,
      final BlockPos pos,
      final PlayerEntity player,
      final BlockHitResult hit) {
    player.openHandledScreen(state.createScreenHandlerFactory(world, pos));
    return ActionResult.success(world.isClient());
  }

  @Override
  protected NamedScreenHandlerFactory createScreenHandlerFactory(
      final BlockState state, final World world, final BlockPos pos) {
    return new SimpleNamedScreenHandlerFactory(
        (syncId, inventory, player) ->
            new BenchScreenHandler(syncId, inventory, ScreenHandlerContext.create(world, pos)),
        getName());
  }
}
