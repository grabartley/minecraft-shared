package com.grahambartley.shared.testserver.awareness;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.api.WatcherLook;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class AwarenessHoldAndSearchGameTest implements FabricGameTest {

  private static final int START = 2;
  private static final Vec3d SPOT = new Vec3d(2.5, 2.0, 6.5);

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessHoldAndSearchGameTest.seeingAnAlertedWatcherHoldsItForTenSecondsMore",
      tickLimit = START + 220)
  public void seeingAnAlertedWatcherHoldsItForTenSecondsMore(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(
        START,
        () -> {
          channel.hold(guard, player, 1);
          channel.saw(guard, player, context.getAbsolute(SPOT));
        });
    context.runAtTick(
        START + AwarenessChannel.ALERT_HOLD_TICKS - 1,
        () -> context.assertTrue(channel.held(guard, player), "held until ten seconds pass"));
    context.runAtTick(
        START + AwarenessChannel.ALERT_HOLD_TICKS + 1,
        () -> {
          context.assertFalse(channel.held(guard, player), "the hold has run out");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessHoldAndSearchGameTest.seeingASuspiciousWatcherDoesNotHoldIt",
      tickLimit = START + 10)
  public void seeingASuspiciousWatcherDoesNotHoldIt(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(
        START,
        () -> {
          channel.set(guard, player, 60.0);
          channel.saw(guard, player, context.getAbsolute(SPOT));
          context.assertFalse(channel.held(guard, player), "not held below full");
          context.assertEquals(channel.value(guard, player), 60.0, "the value stays");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessHoldAndSearchGameTest.aWatcherIsInSightOnlyUntilTheNextScanMisses",
      tickLimit = START + 10)
  public void aWatcherIsInSightOnlyUntilTheNextScanMisses(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(
        START,
        () -> {
          channel.set(guard, player, 30.0);
          channel.saw(guard, player, context.getAbsolute(SPOT));
          context.assertTrue(channel.inSight(guard, player), "just seen");
          context.assertEquals(
              channel.lastSighting(guard, player).orElseThrow().at(),
              context.getAbsolute(SPOT),
              "where it was seen");
        });
    context.runAtTick(
        START + AwarenessChannel.SCAN_INTERVAL_TICKS,
        () -> context.assertTrue(channel.inSight(guard, player), "still within one scan"));
    context.runAtTick(
        START + AwarenessChannel.SCAN_INTERVAL_TICKS + 1,
        () -> {
          context.assertFalse(channel.inSight(guard, player), "a scan went by unseen");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessHoldAndSearchGameTest.aWatcherSearchesOnlyIfItWasHalfWayWhenSightWasLost",
      tickLimit = START + 10)
  public void aWatcherSearchesOnlyIfItWasHalfWayWhenSightWasLost(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final Watcher clerk = Watcher.of(AwarenessKit.guard(context, new BlockPos(7, 2, 1)));
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(
        START,
        () -> {
          channel.set(guard, player, 50.0);
          channel.saw(guard, player, context.getAbsolute(SPOT));
          channel.set(clerk, player, 49.0);
          channel.saw(clerk, player, context.getAbsolute(SPOT));
          context.assertFalse(channel.searches(guard, player), "no search while in sight");
        });
    context.runAtTick(
        START + 5,
        () -> {
          context.assertTrue(channel.searches(guard, player), "half way when lost");
          context.assertFalse(channel.searches(clerk, player), "below half way when lost");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessHoldAndSearchGameTest.forgetUnalertedKeepsOnlyAlertedPlayers",
      tickLimit = START + 10)
  public void forgetUnalertedKeepsOnlyAlertedPlayers(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity alerted = TestPlayers.join(context, AwarenessKit.PLAYER);
    final ServerPlayerEntity suspected = TestPlayers.join(context, new BlockPos(2, 2, 1));
    context.runAtTick(
        START,
        () -> {
          channel.hold(guard, alerted, 100);
          channel.set(guard, suspected, 99.0);
          channel.forgetUnalerted(guard);
          context.assertEquals(channel.value(guard, alerted), 100.0, "the alerted player stays");
          context.assertEquals(channel.value(guard, suspected), 0.0, "the other is forgotten");
          TestPlayers.finish(context, alerted, suspected);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessHoldAndSearchGameTest.aVillagerFacesTheSpotThroughItsBrain")
  public void aVillagerFacesTheSpotThroughItsBrain(final TestContext context) {
    final VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, AwarenessKit.GUARD);
    villager.setAiDisabled(true);
    WatcherLook.face(villager, context.getAbsolute(SPOT));
    context.assertTrue(
        villager
            .getBrain()
            .getOptionalRegisteredMemory(MemoryModuleType.LOOK_TARGET)
            .filter(target -> target.getPos().equals(context.getAbsolute(SPOT)))
            .isPresent(),
        "the villager's brain looks at the spot");
    context.complete();
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessHoldAndSearchGameTest.alertFillsAwarenessAndHoldsIt",
      tickLimit = START + 220)
  public void alertFillsAwarenessAndHoldsIt(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(
        START,
        () -> {
          channel.alert(guard, player);
          context.assertEquals(channel.value(guard, player), AwarenessChannel.MAX, "alerted");
        });
    context.runAtTick(
        START + AwarenessChannel.ALERT_HOLD_TICKS - 1,
        () -> context.assertTrue(channel.held(guard, player), "held until ten seconds pass"));
    context.runAtTick(
        START + AwarenessChannel.ALERT_HOLD_TICKS + 1,
        () -> {
          context.assertFalse(channel.held(guard, player), "the hold has run out");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessHoldAndSearchGameTest.searchesAnyoneOnlyOnceSightOfAPlayerIsLost",
      tickLimit = START + 10)
  public void searchesAnyoneOnlyOnceSightOfAPlayerIsLost(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Watcher guard = Watcher.of(AwarenessKit.guard(context, AwarenessKit.GUARD));
    final ServerPlayerEntity calm = TestPlayers.join(context, AwarenessKit.PLAYER);
    final ServerPlayerEntity lost = TestPlayers.join(context, new BlockPos(2, 2, 1));
    context.runAtTick(
        START,
        () -> {
          context.assertFalse(
              channel.searchesAnyone(guard, context.getWorld()), "nobody to search for");
          channel.set(guard, calm, 30.0);
          channel.saw(guard, calm, context.getAbsolute(SPOT));
          context.assertFalse(
              channel.searchesAnyone(guard, context.getWorld()), "no search while in sight");
          channel.set(guard, lost, 60.0);
          channel.saw(guard, lost, context.getAbsolute(SPOT));
          context.assertFalse(
              channel.searchesAnyone(guard, context.getWorld()), "no search while in sight");
        });
    context.runAtTick(
        START + 5,
        () -> {
          context.assertFalse(channel.searches(guard, calm), "lost below half way, no search");
          context.assertTrue(
              channel.searchesAnyone(guard, context.getWorld()), "searching for the lost player");
          context.assertEquals(
              channel.playersIn(guard, context.getWorld()).size(), 2, "both players are known");
          TestPlayers.finish(context, calm, lost);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessHoldAndSearchGameTest.aSearchingVillagerFacesWhereItLastSawThePlayer",
      tickLimit = START + 10)
  public void aSearchingVillagerFacesWhereItLastSawThePlayer(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, AwarenessKit.GUARD);
    villager.setAiDisabled(true);
    final VillagerEntity unsure = context.spawnEntity(EntityType.VILLAGER, new BlockPos(7, 2, 1));
    unsure.setAiDisabled(true);
    final Watcher watcher = Watcher.of(villager);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.runAtTick(
        START,
        () -> {
          channel.set(watcher, player, 60.0);
          channel.saw(watcher, player, context.getAbsolute(SPOT));
          channel.set(Watcher.of(unsure), player, 49.0);
          channel.saw(Watcher.of(unsure), player, context.getAbsolute(SPOT));
          WatcherLook.faceWhileSearching(channel, villager, player);
          context.assertFalse(lookingAtSpot(context, villager), "no turn while in sight");
        });
    context.runAtTick(
        START + 5,
        () -> {
          WatcherLook.faceWhileSearching(channel, villager, player);
          WatcherLook.faceWhileSearching(channel, unsure, player);
          context.assertTrue(lookingAtSpot(context, villager), "turns to the last sighting");
          context.assertFalse(lookingAtSpot(context, unsure), "lost below half way, no turn");
          TestPlayers.finish(context, player);
        });
  }

  private static boolean lookingAtSpot(final TestContext context, final VillagerEntity villager) {
    return villager
        .getBrain()
        .getOptionalRegisteredMemory(MemoryModuleType.LOOK_TARGET)
        .filter(target -> target.getPos().equals(context.getAbsolute(SPOT)))
        .isPresent();
  }
}
