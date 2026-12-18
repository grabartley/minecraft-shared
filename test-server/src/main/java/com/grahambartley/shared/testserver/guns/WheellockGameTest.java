package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.fire.Gunfire;
import com.grahambartley.shared.guns.item.GunItem;
import com.grahambartley.shared.guns.rule.Wear;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testserver.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class WheellockGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int RELOADED = START + 132;
  static final int DRY_RELOADED = START + 176;
  static final int FOULED_RELOADED = START + 178;

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.aReloadTakesOneBallAndOneShotOfCharge",
      tickLimit = RELOADED + 5)
  public void aReloadTakesOneBallAndOneShotOfCharge(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              GunKit.gun(GunFixtures.WHEELLOCK_PISTOL, GunState.EMPTY.withCharge(20)));
          player.getInventory().insertStack(new ItemStack(GunFixtures.IRON_BALL, 3));
          GunKit.press(player, Hand.MAIN_HAND);
          context.assertTrue(GunItem.reloading(player), "holding use starts the reload");
        });
    context.runAtTick(
        RELOADED - 6,
        () ->
            context.assertEquals(
                GunComponents.state(player.getMainHandStack()).progress(),
                2,
                "the steps done just before 6.5 seconds"));
    context.runAtTick(
        RELOADED,
        () -> {
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(state.chamber().isOf(GunFixtures.IRON_BALL), "the ball is seated");
          context.assertEquals(state.progress(), 0, "the reload progress");
          context.assertEquals(state.charge(), 19, "the charge after the reload");
          context.assertEquals(
              player.getInventory().count(GunFixtures.IRON_BALL),
              2,
              "the balls left after the reload");
          context.assertEquals(
              player.getMainHandStack().getDamage(), 0, "the shots fired while holding use");
          context.assertEquals(GunKit.bullets(context), 0, "the balls in the air");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.aShotSpendsTheBallAndOnePointOfTheGun",
      tickLimit = START + 5)
  public void aShotSpendsTheBallAndOnePointOfTheGun(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              GunKit.muzzleLoaded(GunFixtures.WHEELLOCK_PISTOL, 19, GunFixtures.IRON_BALL));
          player.getInventory().insertStack(new ItemStack(GunFixtures.IRON_BALL, 3));
          player.setPitch(90.0F);
          GunKit.press(player, Hand.MAIN_HAND);
          final ItemStack gun = player.getMainHandStack();
          final GunState state = GunComponents.state(gun);
          context.assertFalse(state.chambered(), "the shot empties the gun");
          context.assertEquals(state.wear(), 1, "the fouling after one shot");
          context.assertEquals(gun.getDamage(), 1, "the gun's damage after one shot");
          context.assertEquals(
              player.getInventory().count(GunFixtures.IRON_BALL),
              3,
              "the spare balls after a shot");
          context.assertEquals(GunKit.bullets(context), 1, "the balls in the air");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.aDryGunDrawsPowderAndBallFromTheBoxFirst",
      tickLimit = DRY_RELOADED + 5)
  public void aDryGunDrawsPowderAndBallFromTheBoxFirst(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND, GunKit.gun(GunFixtures.WHEELLOCK_PISTOL, GunState.EMPTY));
          context.assertTrue(
              player
                  .getInventory()
                  .insertStack(
                      GunKit.box(
                          new ItemStack(Items.GUNPOWDER), new ItemStack(GunFixtures.SILVER_BALL))),
              "the box goes into the bag");
          player.getInventory().insertStack(new ItemStack(Items.GUNPOWDER));
          player.getInventory().insertStack(new ItemStack(GunFixtures.IRON_BALL));
          GunKit.press(player, Hand.MAIN_HAND);
        });
    context.runAtTick(
        DRY_RELOADED - 7,
        () ->
            context.assertEquals(
                GunComponents.state(player.getMainHandStack()).progress(),
                2,
                "the steps done just before a fourth step as long as the others ends"));
    context.runAtTick(
        DRY_RELOADED,
        () -> {
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(
              state.chamber().isOf(GunFixtures.SILVER_BALL), "the ball comes from the box");
          context.assertEquals(state.progress(), 0, "the reload progress");
          context.assertEquals(state.charge(), 19, "the charge after the reload");
          final ItemStack box = GunKit.carried(player, GunFixtures.CARTRIDGE_BOX);
          context.assertFalse(box.isEmpty(), "the box is still carried");
          context.assertEquals(
              GunKit.inBox(box, Items.GUNPOWDER), 0, "the gunpowder left in the box");
          context.assertEquals(
              GunKit.inBox(box, GunFixtures.SILVER_BALL), 0, "the balls left in the box");
          context.assertEquals(
              player.getInventory().count(Items.GUNPOWDER), 1, "the loose gunpowder");
          context.assertEquals(
              player.getInventory().count(GunFixtures.IRON_BALL), 1, "the loose balls");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.aCleaningTakesOneUseAndClearsOnlyTheFouling",
      tickLimit = START + 100)
  public void aCleaningTakesOneUseAndClearsOnlyTheFouling(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final GunState fouled =
        GunState.EMPTY
            .withCharge(7)
            .withChamber(new ItemStack(GunFixtures.IRON_BALL))
            .withWear(15)
            .withSparks(3);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.gun(GunFixtures.WHEELLOCK_PISTOL, fouled));
          player.setStackInHand(Hand.OFF_HAND, new ItemStack(GunFixtures.CLEANING_KIT));
          GunKit.press(player, Hand.OFF_HAND);
        });
    context.runAtTick(
        START + 30,
        () -> {
          context.assertEquals(
              GunComponents.state(player.getMainHandStack()).wear(),
              15,
              "the fouling halfway through the cleaning");
          context.assertEquals(
              player.getOffHandStack().getDamage(), 0, "the kit's damage before the cleaning ends");
        });
    context.runAtTick(
        START + 90,
        () -> {
          context.assertEquals(
              GunComponents.state(player.getMainHandStack()),
              fouled.withWear(0),
              "the gun's state after cleaning");
          context.assertEquals(
              player.getOffHandStack().getDamage(), 1, "the kit's damage after one cleaning");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.aLoadedGunLosesItsBallFullyUnderWater",
      tickLimit = START + 20)
  public void aLoadedGunLosesItsBallFullyUnderWater(final TestContext context) {
    GunKit.isolate();
    final BlockPos feet = new BlockPos(4, 2, 4);
    GunKit.well(context, feet);
    final ServerPlayerEntity player = TestPlayers.join(context, feet);
    context.runAtTick(
        START,
        () ->
            player.setStackInHand(
                Hand.MAIN_HAND,
                GunKit.muzzleLoaded(GunFixtures.WHEELLOCK_PISTOL, 19, GunFixtures.IRON_BALL)));
    context.runAtTick(
        START + 10,
        () -> {
          context.assertTrue(player.isSubmergedInWater(), "the player is fully under water");
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertFalse(state.chambered(), "the water takes the ball");
          context.assertEquals(state.charge(), 19, "the charge after the soaking");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.aMobFiresALoadedWheellock",
      tickLimit = START + 10)
  public void aMobFiresALoadedWheellock(final TestContext context) {
    GunKit.isolate();
    final ZombieEntity zombie = context.spawnEntity(EntityType.ZOMBIE, new BlockPos(4, 2, 1));
    zombie.setAiDisabled(true);
    final IronGolemEntity target = GunKit.golem(context, new BlockPos(4, 2, 6));
    final float[] before = new float[1];
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun =
              GunKit.muzzleLoaded(GunFixtures.WHEELLOCK_PISTOL, 20, GunFixtures.IRON_BALL);
          zombie.setStackInHand(Hand.MAIN_HAND, gun);
          before[0] = target.getHealth();
          context.assertEquals(
              Gunfire.fire(context.getWorld(), zombie, Hand.MAIN_HAND, gun, 0.0F, target),
              Gunfire.Outcome.FIRED,
              "the outcome of the mob's shot");
        });
    context.runAtTick(
        START + 5,
        () -> {
          context.assertEquals(
              before[0] - target.getHealth(), 9.0F, "the damage of the mob's shot");
          context.assertFalse(
              GunComponents.state(zombie.getMainHandStack()).chambered(),
              "the mob's gun is empty after the shot");
          context.complete();
        });
  }

  private static GunOverrides straight() {
    GunOverrides straight =
        GunKit.override(GunOverrides.NONE, GunFixtures.WHEELLOCK_PISTOL, GunStat.STEADY_SPREAD, 0);
    straight = GunKit.override(straight, GunFixtures.WHEELLOCK_PISTOL, GunStat.MOVING_SPREAD, 0);
    return straight;
  }

  private static GunOverrides misfiring() {
    GunOverrides misfiring =
        GunKit.override(
            GunOverrides.NONE, GunFixtures.WHEELLOCK_PISTOL, GunStat.FAILURE_START, 100);
    misfiring = GunKit.override(misfiring, GunFixtures.WHEELLOCK_PISTOL, GunStat.FAILURE_MAX, 100);
    return misfiring;
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "WheellockGameTest.aBallDeals9To16BlocksThenFallsAwayToNothingAt32",
      tickLimit = START + 45)
  public void aBallDeals9To16BlocksThenFallsAwayToNothingAt32(final TestContext context) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = TestPlayers.join(context, new BlockPos(2, 2, 1));
    final int[] ranges = {8, 16, 24, 33};
    final float[] dealt =
        GunKit.dealtAtRanges(
            context,
            shooter,
            START,
            ranges,
            () -> GunKit.muzzleLoaded(GunFixtures.WHEELLOCK_PISTOL, 19, GunFixtures.IRON_BALL));
    context.runAtTick(
        START + ranges.length * GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(dealt[0], 9.0F, "the damage of a ball at 8 blocks");
          context.assertEquals(dealt[1], 9.0F, "the damage of a ball at 16 blocks");
          context.assertTrue(
              dealt[2] > 0.0F && dealt[2] < 9.0F,
              "a ball at 24 blocks has fallen off: " + dealt[2]);
          context.assertEquals(dealt[3], 0.0F, "the damage of a ball past 32 blocks");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.spreadIsOneDegreeStillAndSixOnTheMove",
      tickLimit = START + GunKit.SPREAD_TICKS)
  public void spreadIsOneDegreeStillAndSixOnTheMove(final TestContext context) {
    GunKit.isolate();
    GunKit.checkSpread(
        context,
        START,
        GunKit.muzzleLoaded(GunFixtures.WHEELLOCK_PISTOL, 19, GunFixtures.IRON_BALL),
        1.0F,
        6.0F,
        6.0F);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.aFullyFouledGunReloadsAThirdSlower",
      tickLimit = FOULED_RELOADED + 5)
  public void aFullyFouledGunReloadsAThirdSlower(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              GunKit.gun(GunFixtures.WHEELLOCK_PISTOL, GunState.EMPTY.withCharge(20).withWear(18)));
          player.getInventory().insertStack(new ItemStack(GunFixtures.IRON_BALL, 3));
          GunKit.press(player, Hand.MAIN_HAND);
        });
    context.runAtTick(
        RELOADED + 30,
        () ->
            context.assertEquals(
                GunComponents.state(player.getMainHandStack()).progress(),
                2,
                "the steps a fouled gun has done when a clean one would be loaded"));
    context.runAtTick(
        FOULED_RELOADED,
        () -> {
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(state.chambered(), "a fouled gun is loaded after 8.7 seconds");
          context.assertEquals(state.progress(), 0, "the steps left after 8.7 seconds");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.aBrokenOffReloadKeepsItsStepsAndTheReloaderCannotSprint",
      tickLimit = START + 160)
  public void aBrokenOffReloadKeepsItsStepsAndTheReloaderCannotSprint(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              GunKit.gun(GunFixtures.WHEELLOCK_PISTOL, GunState.EMPTY.withCharge(20)));
          player.getInventory().insertStack(new ItemStack(GunFixtures.IRON_BALL, 3));
          GunKit.press(player, Hand.MAIN_HAND);
        });
    context.runAtTick(START + 10, () -> player.setSprinting(true));
    context.runAtTick(
        START + 12,
        () -> context.assertFalse(player.isSprinting(), "the reloader stops sprinting"));
    context.runAtTick(
        START + 50,
        () -> {
          player.stopUsingItem();
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertEquals(state.progress(), 1, "the steps done when the reload is broken off");
          context.assertEquals(state.charge(), 19, "the charge after the prime step");
        });
    context.runAtTick(START + 55, () -> GunKit.press(player, Hand.MAIN_HAND));
    context.runAtTick(
        START + 150,
        () -> {
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(state.chambered(), "the reload carries on to a loaded gun");
          context.assertEquals(state.progress(), 0, "the steps left after the resumed reload");
          context.assertEquals(state.charge(), 19, "the charge after the whole reload");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.aBlowWithTheOtherHandPausesTheReload",
      tickLimit = START + 70)
  public void aBlowWithTheOtherHandPausesTheReload(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final IronGolemEntity target = GunKit.golem(context, new BlockPos(2, 2, 3));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.OFF_HAND,
              GunKit.gun(GunFixtures.WHEELLOCK_PISTOL, GunState.EMPTY.withCharge(20)));
          player.getInventory().insertStack(new ItemStack(GunFixtures.IRON_BALL, 3));
          GunKit.press(player, Hand.OFF_HAND);
        });
    context.runAtTick(START + 50, () -> player.attack(target));
    context.runAtTick(
        START + 65,
        () -> {
          context.assertFalse(player.isUsingItem(), "the blow pauses the reload");
          context.assertEquals(
              GunComponents.state(player.getOffHandStack()).progress(),
              1,
              "the steps kept through the pause");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.gunpowderInTheOtherHandFillsTheChargeFor20Shots",
      tickLimit = START + 5)
  public void gunpowderInTheOtherHandFillsTheChargeFor20Shots(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND, GunKit.gun(GunFixtures.WHEELLOCK_PISTOL, GunState.EMPTY));
          player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.GUNPOWDER, 2));
          GunKit.press(player, Hand.OFF_HAND);
          context.assertEquals(
              GunComponents.state(player.getMainHandStack()).charge(), 20, "the charge filled");
          context.assertEquals(player.getOffHandStack().getCount(), 1, "the gunpowder left");
          GunKit.press(player, Hand.OFF_HAND);
          context.assertEquals(
              player.getOffHandStack().getCount(), 1, "a charged gun takes no more gunpowder");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.aMisfireKeepsTheBallAndNeverHarmsTheGun",
      tickLimit = START + 5)
  public void aMisfireKeepsTheBallAndNeverHarmsTheGun(final TestContext context) {
    GunKit.isolate(misfiring());
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final IronGolemEntity target = GunKit.golem(context, new BlockPos(4, 2, 6));
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun =
              GunKit.gun(
                  GunFixtures.WHEELLOCK_PISTOL,
                  GunState.EMPTY
                      .withCharge(19)
                      .withChamber(new ItemStack(GunFixtures.IRON_BALL))
                      .withWear(30));
          player.setStackInHand(Hand.MAIN_HAND, gun);
          for (int attempt = 1; attempt <= 2; attempt++) {
            context.assertEquals(
                Gunfire.fire(context.getWorld(), player, Hand.MAIN_HAND, gun, 0.0F, target),
                Gunfire.Outcome.MISFIRE,
                "the outcome of a fully choked shot");
            context.assertTrue(
                GunComponents.state(gun).chamber().isOf(GunFixtures.IRON_BALL),
                "the ball stays after a misfire");
            context.assertEquals(gun.getDamage(), 0, "the gun's damage after a misfire");
          }
          context.assertEquals(GunKit.bullets(context), 0, "the balls in the air");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "WheellockGameTest.foulingFollowsNightbornsStages",
      tickLimit = START + 5)
  public void foulingFollowsNightbornsStages(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND, GunKit.gun(GunFixtures.WHEELLOCK_PISTOL, GunState.EMPTY));
          final GunStats stats = GunKit.stats(player, Hand.MAIN_HAND);
          final Wear wear = Wear.of(stats);
          context.assertEquals(stats.integer(GunStat.CHARGE_SHOTS), 20, "the shots a powder gives");
          context.assertEquals(wear.stage(10), Wear.Stage.CLEAN, "the stage after 10 shots");
          context.assertEquals(wear.stage(11), Wear.Stage.FOULED, "the stage after 11 shots");
          context.assertEquals(wear.stage(18), Wear.Stage.FOULED, "the stage after 18 shots");
          context.assertEquals(wear.reloadStretch(10), 1.0, "the reload stretch when clean");
          context.assertTrue(
              Math.abs(wear.reloadStretch(18) - 1.33) < 1.0E-9,
              "a fully fouled reload is a third longer: " + wear.reloadStretch(18));
          context.assertEquals(wear.failureChance(18), 0.0, "the misfire chance of shot 18");
          context.assertEquals(wear.failureChance(19), 0.1, "the misfire chance of shot 19");
          context.assertEquals(wear.failureChance(20), 0.2, "the misfire chance of shot 20");
          context.assertEquals(wear.failureChance(24), 0.6, "the misfire chance of shot 24");
          context.assertEquals(wear.failureChance(40), 0.6, "the misfire chance of shot 40");
          TestPlayers.finish(context, player);
        });
  }
}
