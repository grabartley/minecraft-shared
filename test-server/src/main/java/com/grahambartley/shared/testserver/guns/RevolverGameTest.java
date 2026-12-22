package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class RevolverGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int ROUND_TICKS = 12;
  static final int SPEEDLOADER_TICKS = 30;
  static final int CYLINDER = 6;

  private static int loaded(final ServerPlayerEntity player) {
    final GunState state = GunComponents.state(player.getMainHandStack());
    return (state.chambered() ? 1 : 0) + state.feed().stream().mapToInt(ItemStack::getCount).sum();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "RevolverGameTest.loadingByHandTakes12TicksARound",
      tickLimit = START + 80)
  public void loadingByHandTakes12TicksARound(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final int full = CYLINDER * ROUND_TICKS;
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.gun(GunFixtures.REVOLVER, GunState.EMPTY));
          player.getInventory().insertStack(new ItemStack(GunFixtures.PISTOL_ROUND, 8));
          context.assertTrue(KeyedReloads.start(player), "the reload key starts a reload");
        });
    context.runAtTick(
        START + full - 3,
        () -> {
          context.assertTrue(KeyedReloads.reloading(player), "still loading the sixth round");
          context.assertEquals(loaded(player), CYLINDER - 1, "the rounds in after five steps");
        });
    context.runAtTick(
        START + full + 3,
        () -> {
          context.assertFalse(KeyedReloads.reloading(player), "the cylinder is full");
          context.assertEquals(loaded(player), CYLINDER, "the rounds in a full cylinder");
          context.assertTrue(
              GunComponents.state(player.getMainHandStack()).chambered(),
              "a round sits under the hammer");
          context.assertEquals(
              player.getInventory().count(GunFixtures.PISTOL_ROUND), 2, "the loose rounds left");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "RevolverGameTest.aSpeedloaderFillsTheCylinderIn30Ticks",
      tickLimit = START + 40)
  public void aSpeedloaderFillsTheCylinderIn30Ticks(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.gun(GunFixtures.REVOLVER, GunState.EMPTY));
          player.getInventory().insertStack(new ItemStack(GunFixtures.SPEEDLOADER));
          player.getInventory().insertStack(new ItemStack(GunFixtures.PISTOL_ROUND, 8));
          context.assertTrue(KeyedReloads.start(player), "the reload key starts a reload");
        });
    context.runAtTick(
        START + SPEEDLOADER_TICKS - 3,
        () -> context.assertEquals(loaded(player), 0, "the rounds in before the speedloader"));
    context.runAtTick(
        START + SPEEDLOADER_TICKS + 3,
        () -> {
          context.assertFalse(KeyedReloads.reloading(player), "the cylinder is full");
          context.assertEquals(loaded(player), CYLINDER, "the rounds in a full cylinder");
          context.assertEquals(
              player.getInventory().count(GunFixtures.SPEEDLOADER), 1, "the speedloader is kept");
          context.assertEquals(
              player.getInventory().count(GunFixtures.PISTOL_ROUND), 2, "the loose rounds left");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "RevolverGameTest.aShotTurnsTheCylinderToTheNextRound",
      tickLimit = START + 5)
  public void aShotTurnsTheCylinderToTheNextRound(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          final ItemStack revolver =
              GunKit.gun(
                  GunFixtures.REVOLVER,
                  GunState.EMPTY
                      .withChamber(new ItemStack(GunFixtures.PISTOL_ROUND))
                      .withFeed(List.of(new ItemStack(GunFixtures.PISTOL_ROUND, CYLINDER - 1))));
          player.setStackInHand(Hand.MAIN_HAND, revolver);
          player.setPitch(90.0F);
          context.assertEquals(
              Shooting.fire(context.getWorld(), player, Hand.MAIN_HAND, revolver, 0.0F, null),
              GunShooting.Outcome.FIRED,
              "the outcome of a loaded revolver's shot");
          context.assertTrue(
              GunComponents.state(revolver).chambered(), "the next round turns under the hammer");
          context.assertEquals(loaded(player), CYLINDER - 1, "the rounds left after one shot");
          TestPlayers.finish(context, player);
        });
  }
}
