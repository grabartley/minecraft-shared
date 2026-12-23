package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.control.Bashes;
import com.grahambartley.shared.guns.control.Inspections;
import com.grahambartley.shared.guns.control.Interactions;
import com.grahambartley.shared.guns.effect.LightSwitch;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.network.InteractPayload;
import com.grahambartley.shared.guns.reload.Cleaning;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GunMayHandleGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final BlockPos FEET = new BlockPos(2, 2, 2);

  private static ItemStack pistol(final GunState state) {
    return GunKit.gun(GunFixtures.SERVICE_PISTOL, state);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMayHandleGameTest.aRefusedHolderFiresAndDoesNothingElse",
      tickLimit = START + 5)
  public void aRefusedHolderFiresAndDoesNothingElse(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun =
              GunKit.fitted(
                  GunKit.chambered(GunFixtures.SERVICE_PISTOL, 0), GunFixtures.FLASHLIGHT);
          player.setStackInHand(Hand.MAIN_HAND, gun);
          player.getInventory().insertStack(GunKit.rounds(12));
          player.addCommandTag(GunFixtures.FIRES_ONLY);
          context.assertFalse(Bashes.bash(player), "a refused bash");
          context.assertFalse(Inspections.inspect(player), "a refused inspection");
          context.assertFalse(KeyedReloads.start(player), "a refused reload");
          Interactions.interact(player, InteractPayload.NOTHING);
          context.assertFalse(LightSwitch.on(gun), "a refused light stays off");
          context.assertEquals(
              Shooting.fire(context.getWorld(), player, Hand.MAIN_HAND, gun, 0.0F, null),
              GunShooting.Outcome.FIRED,
              "the shot of a holder who may only fire");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMayHandleGameTest.aRefusedHolderNeitherClearsNorCleans",
      tickLimit = START + 5)
  public void aRefusedHolderNeitherClearsNorCleans(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND, pistol(GunState.EMPTY.withJammed(true).withWear(40)));
          player.setStackInHand(Hand.OFF_HAND, new ItemStack(GunFixtures.CLEANING_KIT));
          player.addCommandTag(GunFixtures.FIRES_ONLY);
          GunKit.press(player, Hand.MAIN_HAND);
          context.assertFalse(player.isUsingItem(), "a refused holder clears no jam");
          context.assertFalse(
              Cleaning.start(player, Hand.OFF_HAND), "a refused holder cleans no gun");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMayHandleGameTest.aReloadStopsOnceItIsRefused",
      tickLimit = START + 8)
  public void aReloadStopsOnceItIsRefused(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol(GunState.EMPTY));
          player.getInventory().insertStack(GunKit.rounds(12));
          context.assertTrue(KeyedReloads.start(player), "an allowed reload starts");
          player.addCommandTag(GunFixtures.FIRES_ONLY);
        });
    context.runAtTick(
        START + 3,
        () -> {
          context.assertFalse(KeyedReloads.reloading(player), "a refused reload stops");
          context.assertFalse(
              GunComponents.state(player.getMainHandStack()).chambered(),
              "a stopped reload loads nothing");
          TestPlayers.finish(context, player);
        });
  }
}
