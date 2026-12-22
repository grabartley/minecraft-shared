package com.grahambartley.shared.testserver.animation;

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
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ClipSyncGameTest implements FabricGameTest {

  private static final String ARENA = "gb_test_server:gun_arena";
  private static final int START = TestPlayers.READY;
  private static final int LATER = 10;
  private static final BlockPos ACTOR = new BlockPos(2, 2, 2);
  private static final BlockPos WATCHER = new BlockPos(4, 2, 2);
  private static final Clip CLIP =
      new Clip(Identifier.of("gb_test_server", "service_pistol"), "inspect");
  private static final ClipPlay HELD = ClipPlay.held(CLIP, ClipChannel.POSE);
  private static final ClipPlay ONCE = ClipPlay.once(CLIP, ClipChannel.ACTION).lasting(LATER);

  private static ServerPlayerEntity join(final TestContext context, final BlockPos relative) {
    final ServerPlayerEntity player =
        TestPlayers.join(
            context,
            TestPlayerSpec.at(relative)
                .declaring(StartClipPayload.ID.id(), StopClipPayload.ID.id()));
    TestPlayers.beforeEachTick(player, () -> ClientActions.watchSurroundings(player));
    return player;
  }

  private static List<StartClipPayload> starts(
      final ServerPlayerEntity to, final ServerPlayerEntity actor) {
    return ReceivedPackets.payloads(to, StartClipPayload.class).stream()
        .filter(start -> start.entityId() == actor.getId())
        .toList();
  }

  private static List<StopClipPayload> stops(
      final ServerPlayerEntity to, final ServerPlayerEntity actor) {
    return ReceivedPackets.payloads(to, StopClipPayload.class).stream()
        .filter(stop -> stop.entityId() == actor.getId())
        .toList();
  }

  @GameTest(
      templateName = ARENA,
      batchId = "ClipSyncGameTest.aClipReachesThePlayerAndEveryoneWatching",
      tickLimit = START + 5)
  public void aClipReachesThePlayerAndEveryoneWatching(final TestContext context) {
    final ServerPlayerEntity actor = join(context, ACTOR);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        START,
        () -> {
          PlayerClips.start(actor, HELD);
          PlayerClips.start(actor, HELD);
          final StartClipPayload start = new StartClipPayload(actor.getId(), HELD, 0);
          context.assertEquals(starts(actor, actor), List.of(start), "the player's own start");
          context.assertEquals(starts(watcher, actor), List.of(start), "the watcher's start");
          context.assertEquals(
              PlayerClips.playing(actor, ClipChannel.POSE), Optional.of(HELD), "what is playing");

          PlayerClips.stop(actor, ClipChannel.POSE);
          PlayerClips.stop(actor, ClipChannel.POSE);
          final StopClipPayload stop = new StopClipPayload(actor.getId(), ClipChannel.POSE.id());
          context.assertEquals(stops(actor, actor), List.of(stop), "the player's own stop");
          context.assertEquals(stops(watcher, actor), List.of(stop), "the watcher's stop");
          context.assertEquals(
              PlayerClips.playing(actor, ClipChannel.POSE), Optional.empty(), "nothing plays");
          TestPlayers.finish(context, actor, watcher);
        });
  }

  @GameTest(
      templateName = ARENA,
      batchId = "ClipSyncGameTest.aClipForOthersSkipsItsOwnPlayer",
      tickLimit = START + 5)
  public void aClipForOthersSkipsItsOwnPlayer(final TestContext context) {
    final ServerPlayerEntity actor = join(context, ACTOR);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        START,
        () -> {
          PlayerClips.startForOthers(actor, HELD);
          PlayerClips.stop(actor, ClipChannel.POSE);
          context.assertEquals(starts(watcher, actor).size(), 1, "the watcher's starts");
          context.assertEquals(stops(watcher, actor).size(), 1, "the watcher's stops");
          context.assertEquals(starts(actor, actor), List.of(), "the player's own starts");
          context.assertEquals(stops(actor, actor), List.of(), "the player's own stops");
          TestPlayers.finish(context, actor, watcher);
        });
  }

  @GameTest(
      templateName = ARENA,
      batchId = "ClipSyncGameTest.aPlayerWhoArrivesLaterSeesAHeldClipPartWayThrough",
      tickLimit = START + 2 * LATER + START)
  public void aPlayerWhoArrivesLaterSeesAHeldClipPartWayThrough(final TestContext context) {
    final ServerPlayerEntity actor = join(context, ACTOR);
    final AtomicReference<ServerPlayerEntity> late = new AtomicReference<>();
    context.runAtTick(
        START,
        () -> {
          PlayerClips.start(actor, HELD);
          PlayerClips.start(actor, ONCE);
        });
    context.runAtTick(START + 2 * LATER, () -> late.set(join(context, WATCHER)));
    context.runAtTick(
        START + 2 * LATER + START - 1,
        () -> {
          final List<StartClipPayload> seen = starts(late.get(), actor);
          context.assertEquals(
              seen.stream().map(StartClipPayload::play).toList(),
              List.of(HELD),
              "only the clip that is still playing");
          context.assertTrue(
              seen.getFirst().elapsed() >= 2 * LATER,
              "the clip starts part way through: " + seen.getFirst().elapsed());
          TestPlayers.finish(context, actor, late.get());
        });
  }

  @GameTest(
      templateName = ARENA,
      batchId = "ClipSyncGameTest.aClipOnlyForOthersClearsTheOneItsPlayerWasShown",
      tickLimit = START + 5)
  public void aClipOnlyForOthersClearsTheOneItsPlayerWasShown(final TestContext context) {
    final ServerPlayerEntity actor = join(context, ACTOR);
    context.runAtTick(
        START,
        () -> {
          PlayerClips.start(actor, HELD);
          PlayerClips.startForOthers(actor, HELD);
          context.assertEquals(starts(actor, actor).size(), 1, "the player's own starts");
          context.assertEquals(
              stops(actor, actor),
              List.of(new StopClipPayload(actor.getId(), ClipChannel.POSE.id())),
              "the player's own stops");
          TestPlayers.finish(context, actor);
        });
  }

  @GameTest(
      templateName = ARENA,
      batchId = "ClipSyncGameTest.aHeldClipCarriesOnAfterLeavingTheEnd",
      tickLimit = START + 5)
  public void aHeldClipCarriesOnAfterLeavingTheEnd(final TestContext context) {
    final ServerPlayerEntity actor = join(context, ACTOR);
    context.runAtTick(
        START,
        () -> {
          PlayerClips.start(actor, HELD);
          final ServerPlayNetworkHandler client = actor.networkHandler;
          actor.notInAnyWorld = true;
          client.onClientStatus(
              new ClientStatusC2SPacket(ClientStatusC2SPacket.Mode.PERFORM_RESPAWN));
          final ServerPlayerEntity returned = client.player;
          context.assertTrue(returned != actor, "the game makes a new player");
          context.assertEquals(
              PlayerClips.playing(returned, ClipChannel.POSE),
              Optional.of(HELD),
              "what is playing");
          context.assertEquals(
              starts(returned, returned).stream().map(StartClipPayload::play).toList(),
              List.of(HELD, HELD),
              "the player is shown it before and after");
          TestPlayers.finish(context, returned);
        });
  }

  @GameTest(
      templateName = ARENA,
      batchId = "ClipSyncGameTest.aHeldClipCarriesOnInAnotherDimension",
      tickLimit = START + 5)
  public void aHeldClipCarriesOnInAnotherDimension(final TestContext context) {
    final ServerPlayerEntity actor = join(context, ACTOR);
    context.runAtTick(
        START,
        () -> {
          PlayerClips.start(actor, HELD);
          PlayerClips.startForOthers(actor, ONCE);
          actor.teleport(actor.server.getWorld(World.NETHER), 0.5, 100.0, 0.5, 0.0F, 0.0F);
          context.assertEquals(
              starts(actor, actor).stream().map(StartClipPayload::play).toList(),
              List.of(HELD, HELD),
              "the player is shown their own clip before and after");
          context.assertEquals(
              PlayerClips.playing(actor, ClipChannel.POSE), Optional.of(HELD), "what is playing");
          TestPlayers.finish(context, actor);
        });
  }
}
