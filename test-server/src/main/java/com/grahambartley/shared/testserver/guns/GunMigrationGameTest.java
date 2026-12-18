package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testserver.TestPlayers;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.StringNbtReader;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GunMigrationGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;

  static final String SAVED_LOADED_GUN =
      "{id:\"grahambartley_test_server:wheellock_pistol\",count:1,components:{"
          + "\"minecraft:damage\":12,"
          + "\"grahambartley_test_server:legacy_gun\":{powder:19,"
          + "round:{id:\"grahambartley_test_server:iron_ball\",count:1},"
          + "steps:3,fouling:4,sparks:7}}}";

  static final String SAVED_HALF_LOADED_GUN =
      "{id:\"grahambartley_test_server:wheellock_pistol\",count:1,components:{"
          + "\"grahambartley_test_server:legacy_gun\":{powder:19,"
          + "round:{id:\"grahambartley_test_server:silver_ball\",count:1},"
          + "steps:2,fouling:9}}}";

  private static ItemStack saved(final TestContext context, final String snbt) {
    try {
      return ItemStack.fromNbt(context.getWorld().getRegistryManager(), StringNbtReader.parse(snbt))
          .orElseThrow();
    } catch (final CommandSyntaxException error) {
      throw new IllegalStateException(error);
    }
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMigrationGameTest.aSavedGunCarriedInTheBagMovesItsStateOver",
      tickLimit = START + 10)
  public void aSavedGunCarriedInTheBagMovesItsStateOver(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final ItemStack gun = saved(context, SAVED_LOADED_GUN);
    context.assertTrue(gun.contains(GunFixtures.LEGACY_GUN), "the saved stack loads its state");
    context.runAtTick(START, () -> player.getInventory().insertStack(gun));
    context.runAtTick(
        START + 2,
        () -> {
          final ItemStack carried = GunKit.carried(player, GunFixtures.WHEELLOCK_PISTOL);
          context.assertFalse(
              carried.contains(GunFixtures.LEGACY_GUN), "the old component is gone");
          context.assertEquals(
              carried.get(GunComponents.STATE),
              GunState.EMPTY
                  .withCharge(19)
                  .withChamber(new ItemStack(GunFixtures.IRON_BALL))
                  .withWear(4)
                  .withSparks(7),
              "the migrated gun state");
          context.assertEquals(carried.getDamage(), 12, "the migrated gun's damage");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMigrationGameTest.aSavedLoadedGunFiresOnFirstUse",
      tickLimit = START + 5)
  public void aSavedLoadedGunFiresOnFirstUse(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, saved(context, SAVED_LOADED_GUN));
          player.setPitch(90.0F);
          GunKit.press(player, Hand.MAIN_HAND);
          final ItemStack gun = player.getMainHandStack();
          context.assertFalse(gun.contains(GunFixtures.LEGACY_GUN), "using it moves the state");
          context.assertFalse(GunComponents.state(gun).chambered(), "the saved ball is fired");
          context.assertEquals(GunKit.bullets(context), 1, "the balls in the air");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMigrationGameTest.aSavedHalfLoadedGunKeepsTheStepsItFinished",
      tickLimit = START + 10)
  public void aSavedHalfLoadedGunKeepsTheStepsItFinished(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START, () -> player.getInventory().insertStack(saved(context, SAVED_HALF_LOADED_GUN)));
    context.runAtTick(
        START + 2,
        () -> {
          final GunState state =
              GunComponents.state(GunKit.carried(player, GunFixtures.WHEELLOCK_PISTOL));
          context.assertTrue(
              state.chamber().isOf(GunFixtures.SILVER_BALL), "the seated ball comes through");
          context.assertEquals(state.progress(), 2, "the migrated reload progress");
          context.assertEquals(state.wear(), 9, "the migrated fouling");
          TestPlayers.finish(context, player);
        });
  }
}
