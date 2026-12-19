package com.grahambartley.shared.testserver.awareness;

import com.grahambartley.shared.awareness.sight.SightLine;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class AwarenessSightGameTest implements FabricGameTest {

  private static final Vec3d FROM = new Vec3d(1.5, 2.5, 4.5);
  private static final Vec3d TO = new Vec3d(7.5, 2.5, 4.5);
  private static final BlockPos WALL = new BlockPos(4, 2, 4);

  private static boolean clear(final TestContext context, final boolean seeThroughGlass) {
    return SightLine.clear(
        context.getWorld(),
        context.getAbsolute(FROM),
        context.getAbsolute(TO),
        seeThroughGlass ? Optional.of(AwarenessFixtures.SEE_THROUGH) : Optional.empty());
  }

  @GameTest(templateName = AwarenessKit.ARENA)
  public void anOpenLineIsClear(final TestContext context) {
    context.assertTrue(clear(context, false), "nothing in the way");
    context.complete();
  }

  @GameTest(templateName = AwarenessKit.ARENA)
  public void glassInTheTagLetsSightThrough(final TestContext context) {
    context.setBlockState(WALL, Blocks.GLASS);
    context.assertTrue(clear(context, true), "glass the mod lets sight through");
    context.assertFalse(clear(context, false), "glass with no tag");
    context.complete();
  }

  @GameTest(templateName = AwarenessKit.ARENA)
  public void aSolidBlockStopsSight(final TestContext context) {
    context.setBlockState(WALL, Blocks.STONE);
    context.assertFalse(clear(context, true), "stone in the way");
    context.complete();
  }

  @GameTest(templateName = AwarenessKit.ARENA)
  public void aBlockWithNoCollisionDoesNotStopSight(final TestContext context) {
    context.setBlockState(WALL, Blocks.TALL_GRASS);
    context.assertTrue(clear(context, false), "grass in the way");
    context.complete();
  }
}
