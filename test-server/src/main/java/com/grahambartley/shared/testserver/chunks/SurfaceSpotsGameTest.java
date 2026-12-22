package com.grahambartley.shared.testserver.chunks;

import com.grahambartley.shared.chunks.SurfaceSpots;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class SurfaceSpotsGameTest implements FabricGameTest {

  private static final BlockPos FLOOR = BlockPos.ORIGIN;
  private static final BlockPos FAR_AWAY = new BlockPos(16_000_000, 0, 16_000_000);

  private static Optional<BlockPos> found(final TestContext context) {
    return SurfaceSpots.standing(context.getWorld(), context.getAbsolutePos(FLOOR));
  }

  private static void growLeaves(final TestContext context) {
    context.setBlockState(
        FLOOR.up(3), Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true));
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = "surface-solid", skyAccess = true)
  public void aSolidFloorUnderTheSkyCanBeStoodOn(final TestContext context) {
    context.setBlockState(FLOOR, Blocks.STONE);
    context.assertTrue(
        found(context).equals(Optional.of(context.getAbsolutePos(FLOOR.up()))),
        "The block above the floor should be found");
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = "surface-leaves", skyAccess = true)
  public void theSurfaceUnderATreeIsTheGround(final TestContext context) {
    context.setBlockState(FLOOR, Blocks.STONE);
    growLeaves(context);
    context.assertTrue(
        SurfaceSpots.surface(context.getWorld(), context.getAbsolutePos(FLOOR))
            .equals(Optional.of(context.getAbsolutePos(FLOOR.up()))),
        "The surface should be the ground and not the tree top");
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = "surface-shade", skyAccess = true)
  public void shadeIsNotOpenGround(final TestContext context) {
    context.setBlockState(FLOOR, Blocks.STONE);
    context.assertTrue(found(context).isPresent(), "The floor starts out in the open");
    growLeaves(context);
    context.addInstantFinalTask(
        () -> context.assertTrue(found(context).isEmpty(), "Shade should not be stood in"));
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = "surface-unsafe", skyAccess = true)
  public void waterLavaAndPartBlocksCannotBeStoodOn(final TestContext context) {
    for (final Block block : new Block[] {Blocks.WATER, Blocks.LAVA, Blocks.OAK_FENCE}) {
      context.setBlockState(FLOOR, block);
      context.assertTrue(found(context).isEmpty(), block + " should not be stood on");
    }
    context.setBlockState(
        FLOOR,
        Blocks.OAK_STAIRS
            .getDefaultState()
            .with(Properties.BLOCK_HALF, BlockHalf.TOP)
            .with(Properties.WATERLOGGED, true));
    context.assertTrue(found(context).isEmpty(), "A flooded floor should not be stood on");
    context.setBlockState(FLOOR, Blocks.AIR);
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = "surface-unloaded")
  public void aColumnThatIsNotLoadedIsLeftAlone(final TestContext context) {
    context.assertTrue(
        SurfaceSpots.standing(context.getWorld(), FAR_AWAY).isEmpty(), "Nothing should be found");
    context.assertFalse(
        context.getWorld().isChunkLoaded(FAR_AWAY.getX() >> 4, FAR_AWAY.getZ() >> 4),
        "Looking should not load the chunk");
    context.complete();
  }
}
