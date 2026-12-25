package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class SubmachineGunGameTest implements FabricGameTest {

  static final int ROUNDS_IN_BURST = 5;
  static final int START = TestPlayers.READY;
  static final int FIRE_INTERVAL = 2;

  private static ItemStack loaded() {
    return GunKit.chambered(GunFixtures.SUBMACHINE_GUN, 29);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "SubmachineGunGameTest.holdingTheTriggerFiresEveryFireInterval",
      tickLimit = START + 25)
  public void holdingTheTriggerFiresEveryFireInterval(final TestContext context) {
    GunKit.isolate();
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
            GunKit.pull(player);
          }
        });
    context.runAtTick(
        START + 21,
        () -> {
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

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "SubmachineGunGameTest.aTwoHandedGunWillNotFireWithTheOtherHandFull",
      tickLimit = START + 5)
  public void aTwoHandedGunWillNotFireWithTheOtherHandFull(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, loaded());
          player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.TORCH));
          player.setPitch(90.0F);
          GunKit.pull(player);
          context.assertEquals(
              player.getMainHandStack().getDamage(), 0, "the shots fired with the other hand full");
          context.assertEquals(GunKit.bullets(context), 0, "the rounds in the air");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "SubmachineGunGameTest.everyRoundOfABurstLandsThroughHurtImmunity",
      tickLimit = START + 20)
  public void everyRoundOfABurstLandsThroughHurtImmunity(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final IronGolemEntity target = GunKit.golem(context, new BlockPos(2, 2, 5));
    final ItemStack gun = loaded();
    final float before = target.getMaxHealth();
    for (int shot = 0; shot < ROUNDS_IN_BURST; shot++) {
      context.runAtTick(
          START + (long) shot * FIRE_INTERVAL, () -> GunKit.fire(context, player, gun, target));
    }
    context.runAtTick(
        START + ROUNDS_IN_BURST * FIRE_INTERVAL + 5,
        () -> {
          context.assertEquals(
              before - target.getHealth(), 15.0F, "the damage of five rounds of 3 each");
          TestPlayers.finish(context, player);
        });
  }
}
