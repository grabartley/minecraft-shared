package com.grahambartley.shared.testserver.awareness;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.AwarenessState;
import com.grahambartley.shared.awareness.level.Crossing;
import com.grahambartley.shared.awareness.network.AwarenessPayload;
import com.grahambartley.shared.awareness.network.AwarenessSync;
import com.grahambartley.shared.awareness.network.WatcherRef;
import com.grahambartley.shared.awareness.network.WireEntry;
import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class AwarenessSyncGameTest implements FabricGameTest {

  private static final int START = 2;
  private static final int SETTLE = 4;
  private static final BlockPos NETHER_SPAWN = new BlockPos(0, 130, 0);

  private static List<AwarenessPayload> collect(
      final TestContext context, final ServerPlayerEntity player, final int from, final int to) {
    final List<AwarenessPayload> received = new ArrayList<>();
    for (int tick = from; tick <= to; tick++) {
      context.runAtTick(tick, () -> received.addAll(AwarenessKit.received(player)));
    }
    return received;
  }

  private static List<WireEntry> updates(final List<AwarenessPayload> payloads) {
    return payloads.stream().flatMap(payload -> payload.updates().stream()).toList();
  }

  private static List<WatcherRef> removals(final List<AwarenessPayload> payloads) {
    return payloads.stream().flatMap(payload -> payload.removals().stream()).toList();
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.sendsANearbyGuardRoundedDownByEntityId",
      tickLimit = START + SETTLE + 2)
  public void sendsANearbyGuardRoundedDownByEntityId(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final ServerPlayerEntity player = AwarenessKit.listener(context);
    context.runAtTick(
        START,
        () -> {
          AwarenessKit.received(player);
          channel.add(Watcher.of(husk), player, 30.7);
        });
    final List<AwarenessPayload> received = collect(context, player, START + 1, START + SETTLE);
    context.runAtTick(
        START + SETTLE + 1,
        () -> {
          context.assertEquals(received.size(), 1, "payloads for one change");
          context.assertEquals(
              updates(received),
              List.of(
                  new WireEntry(
                      channel.id(),
                      new WatcherRef.EntityRef(husk.getId()),
                      BlockPos.ofFloored(husk.getEyePos()),
                      30,
                      AwarenessState.SUSPICIOUS,
                      Set.of(Crossing.NOTICED))),
              "the guard as sent, with its notice");
          context.assertEquals(removals(received), List.of(), "removals");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.twoPlayersEachGetOnlyTheirOwnValue",
      tickLimit = START + SETTLE + 2)
  public void twoPlayersEachGetOnlyTheirOwnValue(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final ServerPlayerEntity alex = AwarenessKit.listener(context);
    final ServerPlayerEntity sam = AwarenessKit.listener(context, new BlockPos(2, 2, 1));
    context.runAtTick(
        START,
        () -> {
          AwarenessKit.received(alex);
          AwarenessKit.received(sam);
          channel.add(Watcher.of(husk), alex, 30.0);
          channel.add(Watcher.of(husk), sam, 70.0);
        });
    final List<AwarenessPayload> toAlex = collect(context, alex, START + 1, START + SETTLE);
    final List<AwarenessPayload> toSam = collect(context, sam, START + 1, START + SETTLE);
    context.runAtTick(
        START + SETTLE + 1,
        () -> {
          context.assertEquals(
              updates(toAlex).stream().map(WireEntry::value).toList(), List.of(30), "alex");
          context.assertEquals(
              updates(toSam).stream().map(WireEntry::value).toList(), List.of(70), "sam");
          TestPlayers.finish(context, alex, sam);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.sendsEveryOtherTickWhileTheValueChangesThenStops",
      tickLimit = START + 40)
  public void sendsEveryOtherTickWhileTheValueChangesThenStops(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = AwarenessKit.listener(context);
    final List<Integer> addedAt = new ArrayList<>();
    final List<Integer> sentAt = new ArrayList<>();
    final AtomicInteger lastValue = new AtomicInteger();
    context.runAtTick(START, () -> AwarenessKit.received(player));
    for (int tick = START + 1; tick <= START + 36; tick++) {
      final boolean rising = tick <= START + 12;
      context.runAtTick(
          tick,
          () -> {
            final int server = context.getWorld().getServer().getTicks();
            for (final AwarenessPayload payload : AwarenessKit.received(player)) {
              sentAt.add(server - 1);
              payload.updates().forEach(entry -> lastValue.set(entry.value()));
            }
            if (rising) {
              channel.add(guard, player, 1.0);
              addedAt.add(server);
            }
          });
    }
    context.runAtTick(
        START + 37,
        () -> {
          final int interval = AwarenessSync.INTERVAL_TICKS;
          final List<Integer> gaps =
              IntStream.range(1, sentAt.size())
                  .mapToObj(index -> sentAt.get(index) - sentAt.get(index - 1))
                  .toList();
          context.assertEquals(
              Set.copyOf(gaps), Set.of(interval), "the ticks between sends while it changes");
          context.assertTrue(
              sentAt.getFirst() - addedAt.getFirst() < interval,
              "the first change is sent within one interval, sent at "
                  + sentAt
                  + " after adding at "
                  + addedAt);
          context.assertTrue(
              sentAt.getLast() >= addedAt.getLast()
                  && sentAt.getLast() - addedAt.getLast() < interval,
              "the last change is sent within one interval and nothing after it, sent at "
                  + sentAt
                  + " after adding at "
                  + addedAt);
          context.assertEquals(lastValue.get(), 12, "the last change reached the player");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.removesAGuardThatFallsToZero",
      tickLimit = START + 2 * SETTLE + 2)
  public void removesAGuardThatFallsToZero(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final ServerPlayerEntity player = AwarenessKit.listener(context);
    context.runAtTick(START, () -> channel.add(Watcher.of(husk), player, 20.0));
    context.runAtTick(
        START + SETTLE,
        () -> {
          AwarenessKit.received(player);
          channel.set(Watcher.of(husk), player, 0.0);
        });
    final List<AwarenessPayload> received =
        collect(context, player, START + SETTLE + 1, START + 2 * SETTLE);
    context.runAtTick(
        START + 2 * SETTLE + 1,
        () -> {
          context.assertEquals(
              removals(received), List.of(new WatcherRef.EntityRef(husk.getId())), "removals");
          context.assertEquals(updates(received), List.of(), "updates");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.removesAGuardThatIsRemovedFromTheWorld",
      tickLimit = START + 2 * SETTLE + 2)
  public void removesAGuardThatIsRemovedFromTheWorld(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final ServerPlayerEntity player = AwarenessKit.listener(context);
    final int id = husk.getId();
    context.runAtTick(START, () -> channel.add(Watcher.of(husk), player, 20.0));
    context.runAtTick(
        START + SETTLE,
        () -> {
          AwarenessKit.received(player);
          husk.discard();
        });
    final List<AwarenessPayload> received =
        collect(context, player, START + SETTLE + 1, START + 2 * SETTLE);
    context.runAtTick(
        START + 2 * SETTLE + 1,
        () -> {
          context.assertEquals(
              removals(received), List.of(new WatcherRef.EntityRef(id)), "removals");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.aGuardAlertedOutOfRangeComesIntoRangeWithNoCrossing",
      tickLimit = START + 2 * SETTLE + 2)
  public void aGuardAlertedOutOfRangeComesIntoRangeWithNoCrossing(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final ServerPlayerEntity player = AwarenessKit.listener(context);
    context.runAtTick(
        START,
        () -> {
          AwarenessKit.received(player);
          final Vec3d far = husk.getPos().add(48.5, 0.0, 0.0);
          player.requestTeleport(far.x, far.y, far.z);
          channel.set(Watcher.of(husk), player, 100.0);
        });
    final List<AwarenessPayload> away = collect(context, player, START + 1, START + SETTLE);
    context.runAtTick(
        START + SETTLE,
        () -> {
          final Vec3d near = husk.getPos().add(47.5, 0.0, 0.0);
          player.requestTeleport(near.x, near.y, near.z);
        });
    final List<AwarenessPayload> back =
        collect(context, player, START + SETTLE + 1, START + 2 * SETTLE);
    context.runAtTick(
        START + 2 * SETTLE + 1,
        () -> {
          context.assertEquals(updates(away), List.of(), "updates while out of range");
          context.assertEquals(
              updates(back).stream().map(WireEntry::value).toList(), List.of(100), "alerted");
          context.assertEquals(
              updates(back).stream().map(WireEntry::crossed).toList(),
              List.of(Set.of()),
              "no crossing to replay");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.removesAGuardMoreThanFortyEightBlocksAway",
      tickLimit = START + 3 * SETTLE + 2)
  public void removesAGuardMoreThanFortyEightBlocksAway(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final ServerPlayerEntity player = AwarenessKit.listener(context);
    final WatcherRef ref = new WatcherRef.EntityRef(husk.getId());
    context.runAtTick(START, () -> channel.add(Watcher.of(husk), player, 20.0));
    context.runAtTick(
        START + SETTLE,
        () -> {
          AwarenessKit.received(player);
          final Vec3d far = husk.getPos().add(48.5, 0.0, 0.0);
          player.requestTeleport(far.x, far.y, far.z);
        });
    final List<AwarenessPayload> away =
        collect(context, player, START + SETTLE + 1, START + 2 * SETTLE);
    context.runAtTick(
        START + 2 * SETTLE,
        () -> {
          final Vec3d near = husk.getPos().add(47.5, 0.0, 0.0);
          player.requestTeleport(near.x, near.y, near.z);
        });
    final List<AwarenessPayload> back =
        collect(context, player, START + 2 * SETTLE + 1, START + 3 * SETTLE);
    context.runAtTick(
        START + 3 * SETTLE + 1,
        () -> {
          context.assertEquals(removals(away), List.of(ref), "removed beyond 48 blocks");
          context.assertEquals(
              updates(back).stream().map(WireEntry::watcher).toList(),
              List.of(ref),
              "sent again within 48 blocks");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.sendsABlockWatcherByPosition",
      tickLimit = START + SETTLE + 2)
  public void sendsABlockWatcherByPosition(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final BlockPos eye = context.getAbsolutePos(new BlockPos(4, 2, 8));
    final ServerPlayerEntity player = AwarenessKit.listener(context);
    context.runAtTick(
        START,
        () -> {
          AwarenessKit.received(player);
          channel.hold(Watcher.of(context.getWorld(), eye), player, 100);
        });
    final List<AwarenessPayload> received = collect(context, player, START + 1, START + SETTLE);
    context.runAtTick(
        START + SETTLE + 1,
        () -> {
          context.assertEquals(
              updates(received),
              List.of(
                  new WireEntry(
                      channel.id(),
                      new WatcherRef.BlockRef(eye),
                      eye,
                      100,
                      AwarenessState.ALERTED,
                      Set.of(Crossing.NOTICED, Crossing.HALF_WAY, Crossing.ALERTED))),
              "the block as sent, with every crossing");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.sendsNothingWhenTheServerTurnsIndicatorsOff",
      tickLimit = START + SETTLE + 2)
  public void sendsNothingWhenTheServerTurnsIndicatorsOff(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.hidden();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = AwarenessKit.listener(context);
    context.runAtTick(
        START,
        () -> {
          AwarenessKit.received(player);
          channel.add(guard, player, 60.0);
        });
    final List<AwarenessPayload> received = collect(context, player, START + 1, START + SETTLE);
    context.runAtTick(
        START + SETTLE + 1,
        () -> {
          context.assertEquals(received, List.of(), "payloads with indicators off");
          context.assertEquals(channel.value(guard, player), 60.0, "the value is still kept");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.sendsNothingToAPlayerWithoutTheModule",
      tickLimit = START + SETTLE + 2)
  public void sendsNothingToAPlayerWithoutTheModule(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(
        START,
        () -> {
          AwarenessKit.received(player);
          channel.add(guard, player, 60.0);
        });
    final List<AwarenessPayload> received = collect(context, player, START + 1, START + SETTLE);
    context.runAtTick(
        START + SETTLE + 1,
        () -> {
          context.assertEquals(received, List.of(), "payloads to a vanilla client");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.removesEveryWatcherOnADimensionChange",
      tickLimit = START + 2 * SETTLE + 2)
  public void removesEveryWatcherOnADimensionChange(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final BlockPos eye = context.getAbsolutePos(new BlockPos(4, 2, 8));
    final ServerPlayerEntity player = AwarenessKit.listener(context);
    context.runAtTick(
        START,
        () -> {
          channel.add(Watcher.of(husk), player, 20.0);
          channel.add(Watcher.of(context.getWorld(), eye), player, 20.0);
        });
    context.runAtTick(
        START + SETTLE,
        () -> {
          AwarenessKit.received(player);
          player.teleport(
              context.getWorld().getServer().getWorld(World.NETHER), 0.5, 100.0, 0.5, 0.0F, 0.0F);
        });
    final List<AwarenessPayload> received =
        collect(context, player, START + SETTLE + 1, START + 2 * SETTLE);
    context.runAtTick(
        START + 2 * SETTLE + 1,
        () -> {
          context.assertEquals(
              Set.copyOf(removals(received)),
              Set.of(new WatcherRef.EntityRef(husk.getId()), new WatcherRef.BlockRef(eye)),
              "removals after leaving the dimension");
          context.assertEquals(updates(received), List.of(), "updates after leaving");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.removesEveryWatcherWhenIndicatorsAreTurnedOff",
      tickLimit = START + 3 * SETTLE + 2)
  public void removesEveryWatcherWhenIndicatorsAreTurnedOff(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.switchable();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final ServerPlayerEntity player = AwarenessKit.listener(context);
    final WatcherRef ref = new WatcherRef.EntityRef(husk.getId());
    context.runAtTick(
        START,
        () -> {
          AwarenessFixtures.switchIndicators(true);
          channel.add(Watcher.of(husk), player, 20.0);
        });
    context.runAtTick(
        START + SETTLE,
        () -> {
          AwarenessKit.received(player);
          AwarenessFixtures.switchIndicators(false);
          channel.set(Watcher.of(husk), player, 100.0);
        });
    final List<AwarenessPayload> off =
        collect(context, player, START + SETTLE + 1, START + 2 * SETTLE);
    context.runAtTick(START + 2 * SETTLE, () -> AwarenessFixtures.switchIndicators(true));
    final List<AwarenessPayload> on =
        collect(context, player, START + 2 * SETTLE + 1, START + 3 * SETTLE);
    context.runAtTick(
        START + 3 * SETTLE + 1,
        () -> {
          context.assertEquals(removals(off), List.of(ref), "removed when turned off");
          context.assertEquals(updates(off), List.of(), "updates while off");
          context.assertEquals(
              updates(on).stream().map(WireEntry::watcher).toList(),
              List.of(ref),
              "sent again when turned back on");
          context.assertEquals(
              updates(on).stream().map(WireEntry::crossed).toList(),
              List.of(Set.of()),
              "no crossing from while indicators were off");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSyncGameTest.removesEveryWatcherOnARespawnInAnotherDimension",
      tickLimit = START + 2 * SETTLE + 2)
  public void removesEveryWatcherOnARespawnInAnotherDimension(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final ServerPlayerEntity player =
        TestPlayers.join(
            context,
            TestPlayerSpec.at(AwarenessKit.PLAYER)
                .declaring(AwarenessPayload.ID.id())
                .withoutJoinProtection());
    final AtomicReference<ServerPlayerEntity> respawned = new AtomicReference<>(player);
    context.runAtTick(START, () -> channel.add(Watcher.of(husk), player, 20.0));
    context.runAtTick(
        START + SETTLE,
        () -> {
          AwarenessKit.received(player);
          player.setSpawnPoint(World.NETHER, NETHER_SPAWN, 0.0F, true, false);
          player.kill();
          respawned.set(ClientActions.respawn(player));
        });
    final List<AwarenessPayload> received =
        collect(context, player, START + SETTLE + 1, START + 2 * SETTLE);
    context.runAtTick(
        START + 2 * SETTLE + 1,
        () -> {
          context.assertEquals(
              respawned.get().getWorld().getRegistryKey(), World.NETHER, "the respawn world");
          context.assertEquals(
              removals(received),
              List.of(new WatcherRef.EntityRef(husk.getId())),
              "removals after the respawn");
          context.assertEquals(updates(received), List.of(), "updates after the respawn");
          TestPlayers.finish(context, respawned.get());
        });
  }
}
