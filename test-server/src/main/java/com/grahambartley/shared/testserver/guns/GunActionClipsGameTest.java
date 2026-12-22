package com.grahambartley.shared.testserver.guns;

import static com.grahambartley.shared.testserver.guns.GunClipsGameTest.clips;
import static com.grahambartley.shared.testserver.guns.GunClipsGameTest.join;
import static com.grahambartley.shared.testserver.guns.GunClipsGameTest.pressReload;

import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.api.PlayerClips;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.clip.GunChannels;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.network.AimPayload;
import com.grahambartley.shared.guns.network.GunActionPayload;
import com.grahambartley.shared.guns.network.SteadyPayload;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.c2s.common.CustomPayloadC2SPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GunActionClipsGameTest implements FabricGameTest {

  private static final int START = TestPlayers.READY;
  private static final int RELOAD_STEPS = 3;
  private static final int STEP_TICKS = 11;
  private static final int ROUND_TICKS = 12;
  private static final int CLEAR_TICKS = 20;
  private static final int CLEANING_TICKS = 60;
  private static final BlockPos SHOOTER = new BlockPos(2, 2, 2);
  private static final BlockPos WATCHER = new BlockPos(4, 2, 2);
  private static final ClipChannel ACTION = GunChannels.action(Hand.MAIN_HAND);

  private static void send(final ServerPlayerEntity player, final CustomPayload payload) {
    player.networkHandler.onCustomPayload(new CustomPayloadC2SPacket(payload));
  }

  private static ClipPlay action(final ServerPlayerEntity player) {
    return PlayerClips.playing(player, ACTION).orElseThrow();
  }

  private static void checkAction(
      final TestContext context,
      final ServerPlayerEntity player,
      final String clip,
      final int ticks) {
    context.assertEquals(action(player).clip().name(), clip, "the clip that plays");
    context.assertEquals(action(player).ticks(), ticks, "how long " + clip + " lasts");
  }

  private static ItemStack pistol() {
    return GunKit.chambered(GunFixtures.SERVICE_PISTOL, 5);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.anEmptyReloadIsNotCutShortByAnInspectionOrABash",
      tickLimit = START + 20)
  public void anEmptyReloadIsNotCutShortByAnInspectionOrABash(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND, GunKit.gun(GunFixtures.SERVICE_PISTOL, GunState.EMPTY));
          player.getInventory().insertStack(GunKit.rounds(20));
          pressReload(player);
        });
    context.runAtTick(
        START + 5,
        () -> {
          send(player, new GunActionPayload(GunActionPayload.Action.INSPECT));
          send(player, new GunActionPayload(GunActionPayload.Action.BASH));
          checkAction(context, player, "empty_reload", RELOAD_STEPS * STEP_TICKS);
          context.assertEquals(
              clips(watcher, player, ACTION), List.of("empty_reload"), "what others were shown");
          TestPlayers.finish(context, player, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.aGunLoadedARoundAtATimePlaysAClipForEachRound",
      tickLimit = START + 4 * ROUND_TICKS)
  public void aGunLoadedARoundAtATimePlaysAClipForEachRound(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.gun(GunFixtures.REVOLVER, GunState.EMPTY));
          player.getInventory().insertStack(GunKit.rounds(2));
          pressReload(player);
        });
    context.runAtTick(
        START + ROUND_TICKS / 2, () -> checkAction(context, player, "partial_reload", ROUND_TICKS));
    context.runAtTick(
        START + 3 * ROUND_TICKS,
        () -> {
          context.assertEquals(
              clips(player, player, ACTION),
              List.of("partial_reload", "partial_reload"),
              "a clip for each of two rounds");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.aJamADryClickAndClearingItEachPlayTheirClip",
      tickLimit = START + 2 * CLEAR_TICKS)
  public void aJamADryClickAndClearingItEachPlayTheirClip(final TestContext context) {
    GunKit.isolate(
        GunKit.override(
            GunKit.override(
                GunOverrides.NONE, GunFixtures.SERVICE_PISTOL, GunStat.FAILURE_START, 100),
            GunFixtures.SERVICE_PISTOL,
            GunStat.FAILURE_MAX,
            100));
    final ServerPlayerEntity player = join(context, SHOOTER);
    final ItemStack gun = pistol();
    GunComponents.set(gun, GunComponents.state(gun).withWear(100));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, gun);
          context.assertEquals(fire(context, player), GunShooting.Outcome.JAMMED, "a sure jam");
          fire(context, player);
          GunKit.press(player, Hand.MAIN_HAND);
        });
    context.runAtTick(
        START + 5,
        () -> {
          fire(context, player);
          checkAction(context, player, "clear", CLEAR_TICKS);
          context.assertEquals(
              clips(player, player, ACTION),
              List.of("jam", "dry_click", "clear"),
              "a click does not cut into clearing the jam");
        });
    context.runAtTick(
        START + CLEAR_TICKS + 5,
        () -> {
          context.assertTrue(
              PlayerClips.playing(player, ACTION).isEmpty(), "the clip ends with the jam");
          TestPlayers.finish(context, player);
        });
  }

  private static GunShooting.Outcome fire(
      final TestContext context, final ServerPlayerEntity player) {
    return Shooting.fire(
        context.getWorld(), player, Hand.MAIN_HAND, player.getMainHandStack(), 0.0F, null);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.inspectingAndBashingPlayTheirClips",
      tickLimit = START + 5)
  public void inspectingAndBashingPlayTheirClips(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          send(player, new GunActionPayload(GunActionPayload.Action.INSPECT));
          send(player, new GunActionPayload(GunActionPayload.Action.BASH));
          context.assertEquals(
              clips(watcher, player, ACTION), List.of("inspect", "bash"), "what others see");
          context.assertFalse(player.handSwinging, "the bash clip stands in for the arm swing");
          TestPlayers.finish(context, player, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.aBashWithNoClipSwingsTheArm",
      tickLimit = START + 5)
  public void aBashWithNoClipSwingsTheArm(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.BURST_RIFLE, 5));
          send(player, new GunActionPayload(GunActionPayload.Action.BASH));
          context.assertTrue(player.handSwinging, "the arm swings");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.cleaningPlaysAClipForAsLongAsItTakes",
      tickLimit = START + 10)
  public void cleaningPlaysAClipForAsLongAsItTakes(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = pistol();
          GunComponents.set(gun, GunComponents.state(gun).withWear(40));
          player.setStackInHand(Hand.MAIN_HAND, gun);
          player.setStackInHand(Hand.OFF_HAND, new ItemStack(GunFixtures.CLEANING_KIT));
          GunKit.press(player, Hand.OFF_HAND);
          checkAction(context, player, "clean", CLEANING_TICKS);
          player.stopUsingItem();
          context.assertTrue(
              PlayerClips.playing(player, ACTION).isEmpty(), "letting go ends the clip");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.aGunInEachHandMovesOnlyItsOwnHand",
      tickLimit = START + 10)
  public void aGunInEachHandMovesOnlyItsOwnHand(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          player.setStackInHand(Hand.OFF_HAND, pistol());
        });
    context.runAtTick(
        START + 3,
        () -> {
          context.assertEquals(
              Shooting.fire(
                  context.getWorld(), player, Hand.OFF_HAND, player.getOffHandStack(), 0.0F, null),
              GunShooting.Outcome.FIRED,
              "the off hand gun fires");
          context.assertTrue(
              PlayerClips.playing(player, ACTION).isEmpty(), "the main hand gun stays still");
          for (final Hand hand : Hand.values()) {
            context.assertEquals(
                PlayerClips.playing(player, GunChannels.pose(hand)).orElseThrow().hand(),
                ClipHand.only(hand),
                "the hand posed for " + hand);
          }
          context.assertEquals(
              PlayerClips.playing(player, GunChannels.action(Hand.OFF_HAND)).orElseThrow().hand(),
              ClipHand.only(Hand.OFF_HAND),
              "the hand that kicks");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.othersSeeASteadiedBreath",
      tickLimit = START + 20)
  public void othersSeeASteadiedBreath(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          send(player, new AimPayload(true));
        });
    context.runAtTick(START + 5, () -> send(player, new SteadyPayload(true)));
    context.runAtTick(START + 10, () -> send(player, new SteadyPayload(false)));
    context.runAtTick(
        START + 15,
        () -> {
          context.assertEquals(
              clips(watcher, player, GunChannels.pose(Hand.MAIN_HAND)),
              List.of("aimed_idle", "steady", "aimed_idle"),
              "the poses others see");
          TestPlayers.finish(context, player, watcher);
        });
  }
}
