package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.Gunfire;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Unsteadiness;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testserver.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.AfterBatch;
import net.minecraft.test.BeforeBatch;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class ServicePistolGameTest implements FabricGameTest {

  static final String BATCH = "service-pistol";
  static final String STRAIGHT_BATCH = "service-pistol-straight";
  static final int START = TestPlayers.READY;
  static final int FIRE_INTERVAL = 4;
  static final int CLEAN_SHOTS = 60;
  static final int FLIGHT_TICKS = 10;

  @BeforeBatch(batchId = BATCH)
  public void clearReloads(final ServerWorld world) {
    KeyedReloads.clear();
  }

  @BeforeBatch(batchId = STRAIGHT_BATCH)
  public void flyStraight(final ServerWorld world) {
    GunOverrides straight =
        GunKit.override(GunOverrides.NONE, GunFixtures.SERVICE_PISTOL, GunStat.STEADY_SPREAD, 0.0);
    straight = GunKit.override(straight, GunFixtures.SERVICE_PISTOL, GunStat.MOVING_SPREAD, 0.0);
    GunDefinitions.overrides(straight);
  }

  @AfterBatch(batchId = STRAIGHT_BATCH)
  public void spreadAgain(final ServerWorld world) {
    GunDefinitions.overrides(GunOverrides.NONE);
  }

  private static ItemStack loaded(final int inMagazine) {
    return GunKit.magazineFed(GunFixtures.SERVICE_PISTOL, GunFixtures.SERVICE_MAGAZINE, inMagazine);
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 25)
  public void pressesFireNoFasterThanTheFireInterval(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 20)
  public void holdingTheTriggerFiresOnlyOnce(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 30)
  public void aReloadWithARoundChamberedTakes24Ticks(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 40)
  public void aReloadFromEmptyTakes32TicksAndRacksARound(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 10)
  public void attackingWithTheOtherHandStopsAReload(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 5)
  public void aCleanPistolNeverJamsInItsFirst60Shots(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 20)
  public void aSoakedPistolJamsOnItsNextShot(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 30)
  public void holdingUseClearsAJamIn20TicksAndChambersTheNextRound(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 20)
  public void spreadIsSteadyAtRestAndWideOnTheMove(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(1, () -> player.setStackInHand(Hand.MAIN_HAND, loaded(11)));
    context.runAtEveryTick(() -> player.setOnGround(true));
    context.runAtTick(
        START,
        () -> {
          context.assertEquals(spread(player, false), 1.0F, "the spread of a settled shooter");
          final BlockPos step = context.getAbsolutePos(new BlockPos(3, 2, 2));
          player.refreshPositionAndAngles(step.getX() + 0.5, step.getY(), step.getZ() + 0.5, 0, 0);
        });
    context.runAtTick(
        START + 1,
        () -> {
          context.assertEquals(spread(player, false), 5.0F, "the spread of a moving shooter");
          player.setSneaking(true);
          context.assertEquals(spread(player, true), 1.0F, "the spread while sneaking and aiming");
          player.setSneaking(false);
        });
    context.runAtTick(
        START + 15,
        () -> {
          context.assertEquals(spread(player, false), 1.0F, "the spread after standing still");
          TestPlayers.finish(context, player);
        });
  }

  private static float spread(final ServerPlayerEntity player, final boolean aims) {
    final ResolvedGun gun =
        ResolvedGun.of(player, Hand.MAIN_HAND, player.getMainHandStack()).orElseThrow();
    return Unsteadiness.spread(player, gun.stats(), aims);
  }

  @GameTest(templateName = GunKit.LANE, batchId = STRAIGHT_BATCH, tickLimit = START + 40)
  public void damageHoldsToTrueRangeThenFallsAwayToNothing(final TestContext context) {
    final ServerPlayerEntity shooter = TestPlayers.join(context, new BlockPos(2, 2, 1));
    final int[] ranges = {10, 40, 49};
    final float[] dealt = new float[ranges.length];
    for (int shot = 0; shot < ranges.length; shot++) {
      final int index = shot;
      final long firedAt = START + index * FLIGHT_TICKS;
      final IronGolemEntity[] golem = new IronGolemEntity[1];
      context.runAtTick(
          firedAt,
          () -> {
            golem[0] = GunKit.golem(context, new BlockPos(2, 2, 1 + ranges[index]));
            dealt[index] = golem[0].getHealth();
            GunKit.fire(context, shooter, loaded(0), golem[0]);
          });
      context.runAtTick(
          firedAt + FLIGHT_TICKS - 1,
          () -> {
            dealt[index] -= golem[0].getHealth();
            golem[0].discard();
          });
    }
    context.runAtTick(
        START + ranges.length * FLIGHT_TICKS,
        () -> {
          context.assertEquals(dealt[0], 6.0F, "the damage of a round at 10 blocks");
          context.assertTrue(
              dealt[1] > 0.0F && dealt[1] < dealt[0],
              "a round at 40 blocks has fallen off: " + dealt[1]);
          context.assertEquals(dealt[2], 0.0F, "the damage of a round past 48 blocks");
          TestPlayers.finish(context, shooter);
        });
  }
}
