package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.Gunfire;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testserver.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class ServicePistolGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int FIRE_INTERVAL = 4;
  static final int CLEAN_SHOTS = 60;

  private static GunOverrides straight() {
    GunOverrides straight =
        GunKit.override(GunOverrides.NONE, GunFixtures.SERVICE_PISTOL, GunStat.STEADY_SPREAD, 0.0);
    straight = GunKit.override(straight, GunFixtures.SERVICE_PISTOL, GunStat.MOVING_SPREAD, 0.0);
    return straight;
  }

  private static ItemStack loaded(final int inMagazine) {
    return GunKit.magazineFed(GunFixtures.SERVICE_PISTOL, GunFixtures.SERVICE_MAGAZINE, inMagazine);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "ServicePistolGameTest.pressesFireNoFasterThanTheFireInterval",
      tickLimit = START + 25)
  public void pressesFireNoFasterThanTheFireInterval(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START - 1,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, loaded(11));
          player.setPitch(90.0F);
        });
    final List<Long> shots = GunKit.shotTicks(context, player, START, START + 20, true);
    context.runAtTick(
        START + 21,
        () -> {
          context.assertTrue(shots.size() >= 4, "a press each tick fires repeatedly: " + shots);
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
      batchId = "ServicePistolGameTest.holdingTheTriggerFiresOnlyOnce",
      tickLimit = START + 20)
  public void holdingTheTriggerFiresOnlyOnce(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, loaded(11));
          player.setPitch(90.0F);
          GunKit.press(player, Hand.MAIN_HAND);
        });
    context.runAtTick(
        START + 15,
        () -> {
          context.assertTrue(player.isUsingItem(), "the trigger is still held");
          context.assertEquals(
              player.getMainHandStack().getDamage(), 1, "the shots from one held press");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "ServicePistolGameTest.aReloadWithARoundChamberedTakes24Ticks",
      tickLimit = START + 30)
  public void aReloadWithARoundChamberedTakes24Ticks(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, loaded(3));
          player.getInventory().insertStack(GunKit.magazine(GunFixtures.SERVICE_MAGAZINE, 12));
          context.assertTrue(KeyedReloads.start(player), "the reload key starts a reload");
        });
    context.runAtTick(
        START + 22,
        () -> context.assertTrue(KeyedReloads.reloading(player), "still reloading at 22 ticks"));
    context.runAtTick(
        START + 26,
        () -> {
          context.assertFalse(KeyedReloads.reloading(player), "the reload is done by 26 ticks");
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(state.chambered(), "the chambered round stays");
          context.assertEquals(
              GunComponents.magazine(state.magazine()).count(),
              12,
              "the rounds in the new magazine");
          context.assertEquals(
              GunComponents.magazine(GunKit.carried(player, GunFixtures.SERVICE_MAGAZINE)).count(),
              3,
              "the rounds in the returned magazine");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "ServicePistolGameTest.aReloadFromEmptyTakes32TicksAndRacksARound",
      tickLimit = START + 40)
  public void aReloadFromEmptyTakes32TicksAndRacksARound(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              GunKit.gun(
                  GunFixtures.SERVICE_PISTOL,
                  GunState.EMPTY.withMagazine(GunKit.magazine(GunFixtures.SERVICE_MAGAZINE, 0))));
          player.getInventory().insertStack(GunKit.magazine(GunFixtures.SERVICE_MAGAZINE, 12));
          context.assertTrue(KeyedReloads.start(player), "the reload key starts a reload");
        });
    context.runAtTick(
        START + 30,
        () -> context.assertTrue(KeyedReloads.reloading(player), "still reloading at 30 ticks"));
    context.runAtTick(
        START + 35,
        () -> {
          context.assertFalse(KeyedReloads.reloading(player), "the reload is done by 35 ticks");
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(state.chambered(), "racking chambers a round");
          context.assertEquals(
              GunComponents.magazine(state.magazine()).count(),
              11,
              "the rounds left after racking");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "ServicePistolGameTest.attackingWithTheOtherHandStopsAReload",
      tickLimit = START + 10)
  public void attackingWithTheOtherHandStopsAReload(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final IronGolemEntity target = GunKit.golem(context, new BlockPos(2, 2, 4));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.OFF_HAND, loaded(3));
          player.getInventory().insertStack(GunKit.magazine(GunFixtures.SERVICE_MAGAZINE, 12));
          context.assertTrue(KeyedReloads.start(player), "the reload key starts a reload");
        });
    context.runAtTick(
        START + 5,
        () -> {
          context.assertTrue(KeyedReloads.reloading(player), "still reloading before the attack");
          player.attack(target);
          context.assertFalse(
              KeyedReloads.reloading(player), "the reload goes on after the attack");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "ServicePistolGameTest.aCleanPistolNeverJamsInItsFirst60Shots",
      tickLimit = START + 5)
  public void aCleanPistolNeverJamsInItsFirst60Shots(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = loaded(0);
          player.setStackInHand(Hand.MAIN_HAND, gun);
          player.setPitch(90.0F);
          for (int shot = 1; shot <= CLEAN_SHOTS; shot++) {
            GunComponents.set(
                gun, GunComponents.state(gun).withChamber(new ItemStack(GunFixtures.PISTOL_ROUND)));
            context.assertEquals(
                Gunfire.fire(context.getWorld(), player, Hand.MAIN_HAND, gun, 0.0F, null),
                Gunfire.Outcome.FIRED,
                "the outcome of shot " + shot);
          }
          context.assertEquals(
              GunComponents.state(gun).wear(), CLEAN_SHOTS, "the wear after the clean shots");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "ServicePistolGameTest.aSoakedPistolJamsOnItsNextShot",
      tickLimit = START + 20)
  public void aSoakedPistolJamsOnItsNextShot(final TestContext context) {
    GunKit.isolate();
    final BlockPos feet = new BlockPos(4, 2, 4);
    GunKit.well(context, feet);
    final ServerPlayerEntity player = TestPlayers.join(context, feet);
    context.runAtTick(START, () -> player.setStackInHand(Hand.MAIN_HAND, loaded(11)));
    context.runAtTick(
        START + 10,
        () -> {
          context.assertTrue(
              GunComponents.state(player.getMainHandStack()).soaked(), "the water soaks the gun");
          GunKit.press(player, Hand.MAIN_HAND);
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(state.jammed(), "the soaked gun jams");
          context.assertTrue(state.chambered(), "the jammed round stays in the chamber");
          context.assertEquals(
              player.getMainHandStack().getDamage(), 0, "the shots fired by a jammed gun");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "ServicePistolGameTest.holdingUseClearsAJamIn20TicksAndChambersTheNextRound",
      tickLimit = START + 30)
  public void holdingUseClearsAJamIn20TicksAndChambersTheNextRound(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = loaded(11);
          GunComponents.set(gun, GunComponents.state(gun).withJammed(true));
          player.setStackInHand(Hand.MAIN_HAND, gun);
          GunKit.press(player, Hand.MAIN_HAND);
        });
    context.runAtTick(
        START + 15,
        () ->
            context.assertTrue(
                GunComponents.state(player.getMainHandStack()).jammed(),
                "still jammed at 15 ticks"));
    context.runAtTick(
        START + 25,
        () -> {
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertFalse(state.jammed(), "the jam is cleared by 25 ticks");
          context.assertTrue(state.chambered(), "the next round is chambered");
          context.assertEquals(
              GunComponents.magazine(state.magazine()).count(),
              10,
              "the rounds left after clearing the jam");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "ServicePistolGameTest.spreadIsOneDegreeAtRestAndFiveOnTheMove",
      tickLimit = START + GunKit.SPREAD_TICKS)
  public void spreadIsOneDegreeAtRestAndFiveOnTheMove(final TestContext context) {
    GunKit.isolate();
    GunKit.checkSpread(context, START, loaded(11), 1.0F, 5.0F, 1.0F);
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "ServicePistolGameTest.damageHoldsToTrueRangeThenFallsAwayToNothing",
      tickLimit = START + 40)
  public void damageHoldsToTrueRangeThenFallsAwayToNothing(final TestContext context) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = TestPlayers.join(context, new BlockPos(2, 2, 1));
    final int[] ranges = {10, 40, 49};
    final float[] dealt = GunKit.dealtAtRanges(context, shooter, START, ranges, () -> loaded(0));
    context.runAtTick(
        START + ranges.length * GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(dealt[0], 6.0F, "the damage of a round at 10 blocks");
          context.assertTrue(
              dealt[1] > 0.0F && dealt[1] < dealt[0],
              "a round at 40 blocks has fallen off: " + dealt[1]);
          context.assertEquals(dealt[2], 0.0F, "the damage of a round past 48 blocks");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "ServicePistolGameTest.jamsStartAfter60CleanShotsAndRiseTo15Percent",
      tickLimit = START + 5)
  public void jamsStartAfter60CleanShotsAndRiseTo15Percent(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, loaded(11));
          GunKit.checkJamRamp(context, player);
          TestPlayers.finish(context, player);
        });
  }
}
