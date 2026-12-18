package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.testserver.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.AfterBatch;
import net.minecraft.test.BeforeBatch;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class MusketoonGameTest implements FabricGameTest {

  static final String STRAIGHT_BATCH = "musketoon-straight";
  static final int START = TestPlayers.READY;

  @BeforeBatch(batchId = STRAIGHT_BATCH)
  public void flyStraight(final ServerWorld world) {
    GunOverrides straight =
        GunKit.override(GunOverrides.NONE, GunFixtures.MUSKETOON, GunStat.CONE, 0.0);
    straight = GunKit.override(straight, GunFixtures.MUSKETOON, GunStat.KNOCKBACK, 0.0);
    GunDefinitions.overrides(straight);
  }

  @AfterBatch(batchId = STRAIGHT_BATCH)
  public void spreadAgain(final ServerWorld world) {
    GunDefinitions.overrides(GunOverrides.NONE);
  }

  @GameTest(templateName = GunKit.LANE, batchId = STRAIGHT_BATCH, tickLimit = START + 10)
  public void tenPelletsLandAsOneBlowThatFallsAwayWithRange(final TestContext context) {
    final ServerPlayerEntity shooter = TestPlayers.join(context, new BlockPos(2, 2, 1));
    final float[] dealt = new float[3];
    final int[] ranges = {2, 6, 10};
    for (int shot = 0; shot < ranges.length; shot++) {
      final int index = shot;
      context.runAtTick(
          START + index,
          () -> {
            final IronGolemEntity golem =
                GunKit.golem(context, new BlockPos(2, 2, 1 + ranges[index]));
            dealt[index] = GunKit.fire(context, shooter, loaded(), golem);
            golem.discard();
          });
    }
    context.runAtTick(
        START + ranges.length,
        () -> {
          context.assertEquals(dealt[0], 20.0F, "the blow of ten pellets at 2 blocks");
          context.assertTrue(
              dealt[1] < dealt[0] && dealt[1] > 4.0F,
              "a shot at 6 blocks has fallen off: " + dealt[1]);
          context.assertTrue(
              dealt[2] < dealt[1] && dealt[2] > 0.0F,
              "a shot at 10 blocks barely hurts: " + dealt[2]);
          TestPlayers.finish(context, shooter);
        });
  }

  private static ItemStack loaded() {
    return GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.IRON_SHOT);
  }
}
