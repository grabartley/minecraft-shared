package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.testserver.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class SubmachineGunGameTest implements FabricGameTest {

  static final String BATCH = "submachine-gun";
  static final int START = TestPlayers.READY;
  static final int FIRE_INTERVAL = 2;

  private static ItemStack loaded() {
    return GunKit.magazineFed(GunFixtures.SUBMACHINE_GUN, GunFixtures.SMG_MAGAZINE, 29);
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 25)
  public void holdingTheTriggerFiresEveryFireInterval(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START - 1,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, loaded());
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
          context.assertTrue(player.isUsingItem(), "the trigger is still held");
          context.assertTrue(shots.size() >= 10, "a held trigger keeps firing: " + shots);
          for (int shot = 1; shot < shots.size(); shot++) {
            context.assertEquals(
                shots.get(shot) - shots.get(shot - 1),
                (long) FIRE_INTERVAL,
                "the gap between shots " + shots);
          }
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 5)
  public void aTwoHandedGunWillNotFireWithTheOtherHandFull(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, loaded());
          player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.TORCH));
          player.setPitch(90.0F);
          GunKit.press(player, Hand.MAIN_HAND);
          context.assertEquals(
              player.getMainHandStack().getDamage(), 0, "the shots fired with the other hand full");
          context.assertEquals(GunKit.bullets(context), 0, "the rounds in the air");
          TestPlayers.finish(context, player);
        });
  }
}
