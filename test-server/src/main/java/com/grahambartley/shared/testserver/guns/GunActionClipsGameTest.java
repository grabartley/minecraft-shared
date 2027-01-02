package com.grahambartley.shared.testserver.guns;

import static com.grahambartley.shared.testserver.guns.GunClipsGameTest.clips;
import static com.grahambartley.shared.testserver.guns.GunClipsGameTest.join;
import static com.grahambartley.shared.testserver.guns.GunClipsGameTest.pressReload;

import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.api.PlayerClips;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunChannels;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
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
import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class GunActionClipsGameTest implements FabricGameTest {

  private static final int START = TestPlayers.READY;
  private static final int PARTIAL_RELOAD_TICKS = 24;
  private static final int RELOAD_STEPS = 3;
  private static final int STEP_TICKS = 11;
  private static final int ROUND_TICKS = 12;
  private static final int INSERT_OR_RACK_TICKS = 6;
  private static final int MUZZLE_RELOAD_TICKS = 30;
  private static final int CLEAR_TICKS = 20;
  private static final int CLEANING_TICKS = 60;
  private static final BlockPos SHOOTER = new BlockPos(2, 2, 2);
  private static final BlockPos WATCHER = new BlockPos(4, 2, 2);
  private static final Identifier TWO_HANDED = Identifier.of("gb_guns", "two_handed");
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
          context.assertTrue(player.handSwinging, "the bash swings the arm over the reload");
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
      batchId = "GunActionClipsGameTest.othersSeeTheBuiltInClipsOfAGunThatNamesNone",
      tickLimit = START + 20)
  public void othersSeeTheBuiltInClipsOfAGunThatNamesNone(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        START,
        () -> player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.BURST_RIFLE, 5)));
    context.runAtTick(START + 5, () -> send(player, new AimPayload(true)));
    context.runAtTick(
        START + 10, () -> send(player, new GunActionPayload(GunActionPayload.Action.BASH)));
    context.runAtTick(
        START + 15,
        () -> {
          context.assertEquals(
              clips(watcher, player, GunChannels.pose(Hand.MAIN_HAND)),
              List.of("hip_idle", "aimed_idle"),
              "the poses others see");
          context.assertEquals(
              clips(watcher, player, GunChannels.move(Hand.MAIN_HAND)),
              List.of("draw", "aim_in"),
              "the moves others see");
          context.assertEquals(
              clips(watcher, player, ACTION), List.of("bash"), "the action others see");
          context.assertEquals(
              action(player).clip().set(), TWO_HANDED, "the file of a two-handed gun's clips");
          TestPlayers.finish(context, player, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.aBuiltInClipPlaysForEachRoundAndForTheRack",
      tickLimit = START + 5 * INSERT_OR_RACK_TICKS)
  public void aBuiltInClipPlaysForEachRoundAndForTheRack(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND, GunKit.gun(GunFixtures.PUMP_SHOTGUN, GunState.EMPTY));
          player.getInventory().insertStack(new ItemStack(GunFixtures.IRON_SHOT, 2));
          pressReload(player);
        });
    context.runAtTick(
        START + INSERT_OR_RACK_TICKS / 2,
        () -> checkAction(context, player, "load_round", INSERT_OR_RACK_TICKS));
    context.runAtTick(
        START + 4 * INSERT_OR_RACK_TICKS,
        () -> {
          context.assertEquals(
              clips(player, player, ACTION),
              List.of("load_round", "load_round", "clear"),
              "a clip for each of two rounds, then the rack");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.aNamedReloadClipPlaysOnPastTheRoundBeingSeated",
      tickLimit = START + 2 * MUZZLE_RELOAD_TICKS)
  public void aNamedReloadClipPlaysOnPastTheRoundBeingSeated(final TestContext context) {
    GunKit.isolate(
        GunKit.override(
            GunOverrides.NONE,
            GunFixtures.WHEELLOCK_PISTOL,
            GunStat.RELOAD_TICKS,
            MUZZLE_RELOAD_TICKS));
    final ServerPlayerEntity player = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              GunKit.gun(GunFixtures.WHEELLOCK_PISTOL, GunState.EMPTY.withCharge(20)));
          player.getInventory().insertStack(new ItemStack(GunFixtures.IRON_BALL));
          GunKit.press(player, Hand.MAIN_HAND);
        });
    context.runAtTick(
        START + MUZZLE_RELOAD_TICKS + 10,
        () -> {
          final GunState loaded = GunComponents.state(player.getMainHandStack());
          context.assertTrue(
              loaded.chambered() && loaded.progress() == 0, "the ball is seated and rammed");
          context.assertEquals(
              clips(player, player, ACTION),
              List.of("empty_reload"),
              "one clip over the whole reload");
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

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.aModsClipInPlaceOfAGunsOutlastsTheAction",
      tickLimit = START + 10)
  public void aModsClipInPlaceOfAGunsOutlastsTheAction(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = pistol();
          GunComponents.set(gun, GunComponents.state(gun).withJammed(true));
          player.setStackInHand(Hand.MAIN_HAND, gun);
          GunKit.press(player, Hand.MAIN_HAND);
        });
    context.runAtTick(
        START + 3,
        () -> {
          checkAction(context, player, "clear", CLEAR_TICKS);
          final ClipPlay own = ClipPlay.once(action(player).clip(), ACTION).lasting(CLEANING_TICKS);
          PlayerClips.start(player, own);
          player.stopUsingItem();
          context.assertEquals(action(player), own, "what plays once the gun is let go");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.puttingTheCleaningToolAwayEndsTheClip",
      tickLimit = START + 10)
  public void puttingTheCleaningToolAwayEndsTheClip(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    final ClipChannel offHand = GunChannels.action(Hand.OFF_HAND);
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = pistol();
          GunComponents.set(gun, GunComponents.state(gun).withWear(40));
          player.setStackInHand(Hand.OFF_HAND, gun);
          player.setStackInHand(Hand.MAIN_HAND, new ItemStack(GunFixtures.CLEANING_KIT));
          GunKit.press(player, Hand.MAIN_HAND);
        });
    context.runAtTick(
        START + 3,
        () -> {
          context.assertEquals(
              PlayerClips.playing(player, offHand).orElseThrow().clip().name(),
              "clean",
              "the clip while cleaning");
          player.getInventory().selectedSlot = 5;
        });
    context.runAtTick(
        START + 6,
        () -> {
          context.assertTrue(
              PlayerClips.playing(player, offHand).isEmpty(), "the clip ends with the cleaning");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunActionClipsGameTest.noGunClipIsLeftOverAfterLeavingTheEnd",
      tickLimit = START + 10)
  public void noGunClipIsLeftOverAfterLeavingTheEnd(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    final ServerPlayNetworkHandler client = player.networkHandler;
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          player.getInventory().insertStack(GunKit.rounds(20));
          pressReload(player);
        });
    context.runAtTick(
        START + 3,
        () -> {
          checkAction(context, player, "partial_reload", PARTIAL_RELOAD_TICKS);
          player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
          player.notInAnyWorld = true;
          client.onClientStatus(
              new ClientStatusC2SPacket(ClientStatusC2SPacket.Mode.PERFORM_RESPAWN));
        });
    context.runAtTick(
        START + 6,
        () -> {
          context.assertTrue(client.player != player, "the game makes a new player");
          context.assertTrue(
              PlayerClips.playing(client.player, ACTION).isEmpty(), "the reload is over");
          context.assertTrue(
              PlayerClips.playing(client.player, GunChannels.pose(Hand.MAIN_HAND)).isEmpty(),
              "no gun is held");
          TestPlayers.finish(context, client.player);
        });
  }
}
