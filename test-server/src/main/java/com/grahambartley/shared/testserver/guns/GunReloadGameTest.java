package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.network.ReloadPayload;
import com.grahambartley.shared.guns.network.ReloadStepPayload;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.common.CustomPayloadC2SPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GunReloadGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int RELOAD_TICKS = 24;
  static final int EMPTY_RELOAD_TICKS = 33;
  static final int FULL = 12;

  private static ItemStack pistol(final int inFeed) {
    return GunKit.chambered(GunFixtures.SERVICE_PISTOL, inFeed);
  }

  private static void pressReload(final ServerPlayerEntity player) {
    player.networkHandler.onCustomPayload(new CustomPayloadC2SPacket(ReloadPayload.INSTANCE));
  }

  private static int inFeed(final ServerPlayerEntity player, final Hand hand) {
    return Stacks.count(GunComponents.state(player.getStackInHand(hand)).feed());
  }

  private static int inFeed(final GunState state, final Item round) {
    return Stacks.count(state.feed().stream().filter(stack -> stack.isOf(round)).toList());
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunReloadGameTest.theReloadKeyLoadsTheLoadedTypeFirstThenAnyThatFits",
      tickLimit = START + 30)
  public void theReloadKeyLoadsTheLoadedTypeFirstThenAnyThatFits(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol(3));
          player.getInventory().insertStack(new ItemStack(GunFixtures.SUBSONIC_ROUND, 20));
          player.getInventory().insertStack(GunKit.rounds(5));
          pressReload(player);
          context.assertTrue(KeyedReloads.reloading(player), "the reload key starts a reload");
        });
    context.runAtTick(
        START + RELOAD_TICKS + 2,
        () -> {
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertEquals(
              inFeed(state, GunFixtures.PISTOL_ROUND), 8, "every carried round of the loaded type");
          context.assertEquals(
              inFeed(state, GunFixtures.SUBSONIC_ROUND), 4, "the room left, filled with others");
          context.assertEquals(
              player.getInventory().count(GunFixtures.SUBSONIC_ROUND), 16, "the others left over");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunReloadGameTest.onePressReloadsTheMainHandGunThenTheOther",
      tickLimit = START + 60)
  public void onePressReloadsTheMainHandGunThenTheOther(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol(3));
          player.setStackInHand(Hand.OFF_HAND, pistol(5));
          player.getInventory().insertStack(GunKit.rounds(20));
          pressReload(player);
        });
    context.runAtTick(
        START + RELOAD_TICKS + 2,
        () -> {
          context.assertEquals(inFeed(player, Hand.MAIN_HAND), FULL, "the main hand gun's rounds");
          context.assertEquals(inFeed(player, Hand.OFF_HAND), 5, "the other gun waits its turn");
          context.assertTrue(KeyedReloads.reloading(player), "the other gun reloads next");
        });
    context.runAtTick(
        START + 2 * RELOAD_TICKS + 4,
        () -> {
          context.assertFalse(KeyedReloads.reloading(player), "both reloads are done");
          context.assertEquals(inFeed(player, Hand.OFF_HAND), FULL, "the other gun's rounds");
          context.assertEquals(
              player.getInventory().count(GunFixtures.PISTOL_ROUND), 4, "the loose rounds left");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunReloadGameTest.holdingUseDuringAKeyedReloadDoesNotSpeedItUp",
      tickLimit = START + 40)
  public void holdingUseDuringAKeyedReloadDoesNotSpeedItUp(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND, GunKit.gun(GunFixtures.SERVICE_PISTOL, GunState.EMPTY));
          player.getInventory().insertStack(GunKit.rounds(20));
          pressReload(player);
        });
    context.runAtTick(START + 2, () -> GunKit.press(player, Hand.MAIN_HAND));
    context.runAtTick(
        START + EMPTY_RELOAD_TICKS - 3,
        () -> {
          context.assertTrue(player.isUsingItem(), "use is held through the reload");
          context.assertTrue(KeyedReloads.reloading(player), "the reload keeps its own time");
          context.assertFalse(
              GunComponents.state(player.getMainHandStack()).chambered(), "nothing chambered yet");
        });
    context.runAtTick(
        START + EMPTY_RELOAD_TICKS + 3,
        () -> {
          context.assertTrue(
              GunComponents.state(player.getMainHandStack()).chambered(), "the gun is ready");
          context.assertFalse(GunShooting.reloading(player), "no second reload follows");
          context.assertFalse(player.isUsingItem(), "the hold ends with the reload");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunReloadGameTest.holdingUseOnTheOtherGunWaitsForTheKeyedReload",
      tickLimit = START + 40)
  public void holdingUseOnTheOtherGunWaitsForTheKeyedReload(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol(3));
          player.setStackInHand(
              Hand.OFF_HAND, GunKit.gun(GunFixtures.SERVICE_PISTOL, GunState.EMPTY));
          player.getInventory().insertStack(GunKit.rounds(30));
          pressReload(player);
          GunKit.press(player, Hand.OFF_HAND);
        });
    context.runAtTick(
        START + RELOAD_TICKS + 2,
        () -> {
          context.assertEquals(inFeed(player, Hand.MAIN_HAND), FULL, "the main hand gun's rounds");
          final GunState other = GunComponents.state(player.getOffHandStack());
          context.assertTrue(
              other.progress() == 0 && inFeed(player, Hand.OFF_HAND) == 0,
              "the other gun has not started before its turn");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunReloadGameTest.firingBreaksOffAReload",
      tickLimit = START + 30)
  public void firingBreaksOffAReload(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol(3));
          player.getInventory().insertStack(GunKit.rounds(20));
          pressReload(player);
        });
    context.runAtTick(
        START + 5,
        () -> {
          context.assertTrue(KeyedReloads.reloading(player), "the reload is under way");
          GunKit.pull(player);
          context.assertFalse(KeyedReloads.reloading(player), "the shot breaks off the reload");
          context.assertEquals(inFeed(player, Hand.MAIN_HAND), 2, "the shot spends a round");
        });
    context.runAtTick(
        START + RELOAD_TICKS + 4,
        () -> {
          context.assertEquals(inFeed(player, Hand.MAIN_HAND), 2, "nothing is loaded afterwards");
          context.assertEquals(
              player.getInventory().count(GunFixtures.PISTOL_ROUND), 20, "no loose round is lost");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunReloadGameTest.thePlayerIsToldEachStepAndASecondPressChangesNothing",
      tickLimit = START + 30)
  public void thePlayerIsToldEachStepAndASecondPressChangesNothing(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          ClientActions.declareChannels(player, ReloadStepPayload.ID.id());
          player.setStackInHand(Hand.MAIN_HAND, pistol(3));
          player.getInventory().insertStack(GunKit.rounds(20));
          ReceivedPackets.forget(player);
          pressReload(player);
        });
    context.runAtTick(START + 5, () -> pressReload(player));
    context.runAtTick(
        START + RELOAD_TICKS + 2,
        () -> {
          final int step = RELOAD_TICKS / 2;
          final List<ReloadStepPayload> told =
              ReceivedPackets.payloads(player, ReloadStepPayload.class);
          context.assertTrue(
              told.equals(
                  List.of(
                      new ReloadStepPayload(true, 2, step),
                      new ReloadStepPayload(true, 1, step),
                      ReloadStepPayload.ENDED)),
              "two steps and the end, once each: " + told);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunReloadGameTest.theReloadKeyHasRoomToFillOnlyInGunsItReloads")
  public void theReloadKeyHasRoomToFillOnlyInGunsItReloads(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.assertFalse(KeyedReloads.hasRoom(player), "room with no gun");
    player.setStackInHand(Hand.MAIN_HAND, pistol(FULL));
    context.assertFalse(KeyedReloads.hasRoom(player), "room in a full gun");
    player.setStackInHand(Hand.OFF_HAND, pistol(FULL - 1));
    context.assertTrue(KeyedReloads.hasRoom(player), "room in the other hand's gun");
    player.setStackInHand(Hand.OFF_HAND, GunKit.gun(GunFixtures.MUSKETOON, GunState.EMPTY));
    context.assertFalse(KeyedReloads.hasRoom(player), "room in a gun the key does not reload");
    TestPlayers.finish(context, player);
  }
}
