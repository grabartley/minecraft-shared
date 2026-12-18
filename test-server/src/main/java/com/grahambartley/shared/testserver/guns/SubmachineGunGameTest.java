package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testserver.TestPlayers;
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
    return GunKit.magazineFed(GunFixtures.SUBMACHINE_GUN, GunFixtures.SMG_MAGAZINE, 29);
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
          GunKit.press(player, Hand.MAIN_HAND);
          context.assertEquals(
              player.getMainHandStack().getDamage(), 0, "the shots fired with the other hand full");
          context.assertEquals(GunKit.bullets(context), 0, "the rounds in the air");
          TestPlayers.finish(context, player);
        });
  }

  private static GunOverrides straight() {
    GunOverrides straight =
        GunKit.override(GunOverrides.NONE, GunFixtures.SUBMACHINE_GUN, GunStat.STEADY_SPREAD, 0);
    straight = GunKit.override(straight, GunFixtures.SUBMACHINE_GUN, GunStat.MOVING_SPREAD, 0);
    return straight;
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

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "SubmachineGunGameTest.damageHoldsTo16BlocksThenFallsAwayToNothingAt32",
      tickLimit = START + 35)
  public void damageHoldsTo16BlocksThenFallsAwayToNothingAt32(final TestContext context) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = TestPlayers.join(context, new BlockPos(2, 2, 1));
    final int[] ranges = {8, 24, 33};
    final float[] dealt = GunKit.dealtAtRanges(context, shooter, START, ranges, () -> loaded());
    context.runAtTick(
        START + ranges.length * GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(dealt[0], 3.0F, "the damage of a round at 8 blocks");
          context.assertTrue(
              dealt[1] > 0.0F && dealt[1] < 3.0F,
              "a round at 24 blocks has fallen off: " + dealt[1]);
          context.assertEquals(dealt[2], 0.0F, "the damage of a round past 32 blocks");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "SubmachineGunGameTest.spreadIsThreeDegreesAtRestAndEightOnTheMove",
      tickLimit = START + GunKit.SPREAD_TICKS)
  public void spreadIsThreeDegreesAtRestAndEightOnTheMove(final TestContext context) {
    GunKit.isolate();
    GunKit.checkSpread(context, START, loaded(), 3.0F, 8.0F, 3.0F);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "SubmachineGunGameTest.aPartialReloadTakes36TicksAndKeepsTheChamberedRound",
      tickLimit = START + 45)
  public void aPartialReloadTakes36TicksAndKeepsTheChamberedRound(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              GunKit.magazineFed(GunFixtures.SUBMACHINE_GUN, GunFixtures.SMG_MAGAZINE, 4));
          player.getInventory().insertStack(GunKit.magazine(GunFixtures.SMG_MAGAZINE, 30));
          context.assertTrue(KeyedReloads.start(player), "the reload key starts a reload");
        });
    context.runAtTick(
        START + 33,
        () -> context.assertTrue(KeyedReloads.reloading(player), "still reloading at 33 ticks"));
    context.runAtTick(
        START + 39,
        () -> {
          context.assertFalse(KeyedReloads.reloading(player), "the reload is done by 39 ticks");
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(state.chambered(), "the chambered round stays");
          context.assertEquals(
              GunComponents.magazine(state.magazine()).count(), 30, "the rounds in the magazine");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "SubmachineGunGameTest.anEmptyReloadTakes48TicksAndRacksARound",
      tickLimit = START + 60)
  public void anEmptyReloadTakes48TicksAndRacksARound(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              GunKit.gun(
                  GunFixtures.SUBMACHINE_GUN,
                  GunState.EMPTY.withMagazine(GunKit.magazine(GunFixtures.SMG_MAGAZINE, 0))));
          player.getInventory().insertStack(GunKit.magazine(GunFixtures.SMG_MAGAZINE, 30));
          context.assertTrue(KeyedReloads.start(player), "the reload key starts a reload");
        });
    context.runAtTick(
        START + 45,
        () -> context.assertTrue(KeyedReloads.reloading(player), "still reloading at 45 ticks"));
    context.runAtTick(
        START + 51,
        () -> {
          context.assertFalse(KeyedReloads.reloading(player), "the reload is done by 51 ticks");
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(state.chambered(), "a round is racked");
          context.assertEquals(
              GunComponents.magazine(state.magazine()).count(), 29, "the rounds in the magazine");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "SubmachineGunGameTest.jamsStartAfter60CleanShotsAndRiseTo15Percent",
      tickLimit = START + 5)
  public void jamsStartAfter60CleanShotsAndRiseTo15Percent(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, loaded());
          GunKit.checkJamRamp(context, player);
          TestPlayers.finish(context, player);
        });
  }
}
