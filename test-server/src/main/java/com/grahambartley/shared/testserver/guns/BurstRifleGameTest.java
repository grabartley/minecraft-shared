package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.testserver.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class BurstRifleGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int BURST_SHOTS = 3;
  static final int BURST_GAP = 2;

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "BurstRifleGameTest.onePressFiresAWholeBurstThenStops",
      tickLimit = START + 25)
  public void onePressFiresAWholeBurstThenStops(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START - 1,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              GunKit.magazineFed(GunFixtures.BURST_RIFLE, GunFixtures.SMG_MAGAZINE, 29));
          player.setPitch(90.0F);
        });
    final List<Long> shots = GunKit.shotTicks(context, player, START, START + 20, false);
    TestPlayers.beforeEachTick(
        player,
        () -> {
          if (context.getTick() == START) {
            GunKit.press(player, Hand.MAIN_HAND);
          }
        });
    context.runAtTick(
        START + 21,
        () -> {
          context.assertEquals(shots.size(), BURST_SHOTS, "the shots from one press " + shots);
          for (int shot = 1; shot < shots.size(); shot++) {
            context.assertEquals(
                shots.get(shot) - shots.get(shot - 1),
                (long) BURST_GAP,
                "the gap between shots " + shots);
          }
          TestPlayers.finish(context, player);
        });
  }
}
