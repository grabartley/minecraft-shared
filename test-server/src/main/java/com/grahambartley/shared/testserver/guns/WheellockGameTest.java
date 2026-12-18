package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.fire.Gunfire;
import com.grahambartley.shared.guns.item.GunItem;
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

  static final String BATCH = "wheellock";
  static final int START = TestPlayers.READY;
  static final int RELOADED = START + 140;
  static final int DRY_RELOADED = START + 185;

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = RELOADED + 5)
  public void aReloadTakesOneBallAndOneShotOfCharge(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 5)
  public void aShotSpendsTheBallAndOnePointOfTheGun(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = DRY_RELOADED + 5)
  public void aDryGunDrawsPowderAndBallFromTheBoxFirst(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 100)
  public void aCleaningTakesOneUseAndClearsOnlyTheFouling(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 20)
  public void aLoadedGunLosesItsBallFullyUnderWater(final TestContext context) {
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

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 10)
  public void aMobFiresALoadedWheellock(final TestContext context) {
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
              "the mob's gun is still loaded after the shot");
          context.complete();
        });
  }
}
