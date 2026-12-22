package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.api.PlayerClips;
import com.grahambartley.shared.animation.network.StartClipPayload;
import com.grahambartley.shared.animation.network.StopClipPayload;
import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.clip.GunChannels;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.network.ReloadPayload;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.network.packet.c2s.common.CustomPayloadC2SPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GunClipsGameTest implements FabricGameTest {

  private static final int START = TestPlayers.READY;
  private static final int RELOAD_TICKS = 24;
  private static final BlockPos SHOOTER = new BlockPos(2, 2, 2);
  private static final BlockPos WATCHER = new BlockPos(4, 2, 2);
  private static final ClipChannel POSE = GunChannels.pose(Hand.MAIN_HAND);
  private static final ClipChannel MOVE = GunChannels.move(Hand.MAIN_HAND);
  private static final ClipChannel ACTION = GunChannels.action(Hand.MAIN_HAND);

  private static ServerPlayerEntity join(final TestContext context, final BlockPos relative) {
    final ServerPlayerEntity player =
        TestPlayers.join(
            context,
            TestPlayerSpec.at(relative)
                .declaring(StartClipPayload.ID.id(), StopClipPayload.ID.id()));
    TestPlayers.beforeEachTick(player, () -> ClientActions.watchSurroundings(player));
    return player;
  }

  private static List<String> clips(
      final ServerPlayerEntity to, final ServerPlayerEntity actor, final ClipChannel channel) {
    return ReceivedPackets.payloads(to, StartClipPayload.class).stream()
        .filter(start -> start.entityId() == actor.getId())
        .map(StartClipPayload::play)
        .filter(play -> play.channel().equals(channel))
        .map(ClipPlay::clip)
        .map(Clip::name)
        .toList();
  }

  private static void pressReload(final ServerPlayerEntity player) {
    player.networkHandler.onCustomPayload(new CustomPayloadC2SPacket(ReloadPayload.INSTANCE));
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunClipsGameTest.othersSeeTheGunDrawnHeldAimedAndPutAway",
      tickLimit = START + 20)
  public void othersSeeTheGunDrawnHeldAimedAndPutAway(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        START,
        () ->
            player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.SERVICE_PISTOL, 5)));
    context.runAtTick(START + 5, () -> Aims.want(player, true));
    context.runAtTick(START + 10, () -> player.getInventory().selectedSlot = 1);
    context.runAtTick(
        START + 15,
        () -> {
          context.assertEquals(
              clips(watcher, player, POSE), List.of("hip_idle", "aimed_idle"), "the poses");
          context.assertEquals(
              clips(watcher, player, MOVE), List.of("draw", "aim_in"), "the moves between them");
          context.assertEquals(
              clips(player, player, POSE), List.of(), "the holder poses their own gun");
          context.assertTrue(
              PlayerClips.playing(player, POSE).isEmpty(), "no gun pose without the gun");
          TestPlayers.finish(context, player, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunClipsGameTest.aShotPlaysItsClipForTheShooterAndOthers",
      tickLimit = START + 20)
  public void aShotPlaysItsClipForTheShooterAndOthers(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    final IronGolemEntity golem = GunKit.golem(context, new BlockPos(2, 2, 6));
    context.runAtTick(
        START,
        () -> GunKit.fire(context, player, GunKit.chambered(GunFixtures.SERVICE_PISTOL, 5), golem));
    context.runAtTick(START + 2, () -> Aims.want(player, true));
    context.runAtTick(
        START + 10,
        () -> {
          GunKit.fire(context, player, player.getMainHandStack(), golem);
          final List<String> shots = List.of("hip_fire", "aimed_fire");
          context.assertEquals(clips(player, player, ACTION), shots, "what the shooter plays");
          context.assertEquals(clips(watcher, player, ACTION), shots, "what others see");
          TestPlayers.finish(context, player, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunClipsGameTest.aReloadClipLastsTheReloadAndStopsWhenItIsCutShort",
      tickLimit = START + 20)
  public void aReloadClipLastsTheReloadAndStopsWhenItIsCutShort(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.SERVICE_PISTOL, 3));
          player.getInventory().insertStack(GunKit.rounds(20));
          pressReload(player);
        });
    context.runAtTick(
        START + 5,
        () -> {
          final ClipPlay reload = PlayerClips.playing(player, ACTION).orElseThrow();
          context.assertEquals(reload.clip().name(), "partial_reload", "the reload's clip");
          context.assertEquals(reload.ticks(), RELOAD_TICKS, "how long the clip lasts");
          player.getInventory().selectedSlot = 5;
        });
    context.runAtTick(
        START + 10,
        () -> {
          context.assertTrue(
              PlayerClips.playing(player, ACTION).isEmpty(), "putting the gun away ends the clip");
          TestPlayers.finish(context, player);
        });
  }
}
