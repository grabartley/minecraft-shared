package com.grahambartley.shared.testserver.awareness;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.AwarenessState;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class AwarenessStoreGameTest implements FabricGameTest {

  private static final int START = 2;

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessStoreGameTest.holdsThroughTheQuietTimeThenFallsToCalm",
      tickLimit = START + 120)
  public void holdsThroughTheQuietTimeThenFallsToCalm(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(START, () -> channel.add(guard, player, 30.0));
    context.runAtTick(
        START + 39,
        () -> {
          context.assertEquals(channel.value(guard, player), 30.0, "the value before the fall");
          context.assertEquals(
              channel.state(guard, player), AwarenessState.SUSPICIOUS, "the state while quiet");
        });
    context.runAtTick(
        START + 50,
        () -> {
          context.assertEquals(channel.value(guard, player), 25.0, "the value after 10 ticks");
          context.assertEquals(
              channel.state(guard, player), AwarenessState.SEARCHING, "the state while falling");
        });
    context.runAtTick(
        START + 110,
        () -> {
          context.assertEquals(channel.value(guard, player), 0.0, "the value once fallen");
          context.assertEquals(
              channel.state(guard, player), AwarenessState.CALM, "the state once fallen");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessStoreGameTest.aHoldUntilReleasedLastsUntilReleased",
      tickLimit = START + 70)
  public void aHoldUntilReleasedLastsUntilReleased(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(START, () -> channel.holdUntilReleased(guard, player));
    context.runAtTick(
        START + 60,
        () -> {
          context.assertEquals(channel.value(guard, player), 100.0, "the value while held");
          channel.release(guard, player);
        });
    context.runAtTick(
        START + 62,
        () -> {
          context.assertEquals(channel.value(guard, player), 99.0, "two ticks of fall");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessStoreGameTest.eachCrossingFiresItsEventOnce",
      tickLimit = START + 5)
  public void eachCrossingFiresItsEventOnce(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(
        START,
        () -> {
          channel.add(guard, player, 10.0);
          channel.add(guard, player, 45.0);
          channel.add(guard, player, 10.0);
          channel.hold(guard, player, 40);
          channel.set(guard, player, 20.0);
          channel.add(guard, player, 40.0);
          context.assertEquals(
              AwarenessFixtures.fired(player),
              List.of(
                  AwarenessFixtures.Fired.NOTICED,
                  AwarenessFixtures.Fired.HALF_WAY,
                  AwarenessFixtures.Fired.ALERTED,
                  AwarenessFixtures.Fired.HALF_WAY),
              "the events this player's changes fired");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessStoreGameTest.aWatcherThatIsRemovedIsForgotten",
      tickLimit = START + 5)
  public void aWatcherThatIsRemovedIsForgotten(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final Watcher guard = Watcher.of(husk);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(
        START,
        () -> {
          channel.add(guard, player, 60.0);
          husk.discard();
        });
    context.runAtTick(
        START + 1,
        () -> {
          context.assertEquals(channel.value(guard, player), 0.0, "the removed guard's value");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessStoreGameTest.removingAWatcherTellsListeners")
  public void removingAWatcherTellsListeners(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    channel.add(Watcher.of(husk), player, 30.0);
    AwarenessFixtures.clearRemovals();
    husk.discard();
    context.assertTrue(
        AwarenessFixtures.removals()
            .equals(List.of(new AwarenessFixtures.Removal(Watcher.of(husk), false))),
        "the husk is reported once, after the channel forgot it: " + AwarenessFixtures.removals());
    context.complete();
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessStoreGameTest.forgetsAPlayerWhoLeaves",
      tickLimit = START + 4)
  public void forgetsAPlayerWhoLeaves(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(START, () -> channel.add(guard, player, 30.0));
    context.runAtTick(
        START + 1,
        () -> {
          context.assertEquals(channel.value(guard, player), 30.0, "the value before leaving");
          TestPlayers.leave(player);
          context.assertFalse(
              context.getWorld().getServer().getPlayerManager().getPlayerList().contains(player),
              "the player left");
          context.assertEquals(channel.value(guard, player), 0.0, "the value after leaving");
          context.assertEquals(
              channel.state(guard, player), AwarenessState.CALM, "the state after leaving");
          context.complete();
        });
  }
}
