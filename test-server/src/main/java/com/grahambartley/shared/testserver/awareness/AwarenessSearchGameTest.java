package com.grahambartley.shared.testserver.awareness;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.AwarenessSearchGoal;
import com.grahambartley.shared.awareness.api.SearchPlan;
import com.grahambartley.shared.awareness.api.SearchRoutine;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class AwarenessSearchGameTest implements FabricGameTest {

  private static final int START = 2;
  private static final int LOST = START + AwarenessChannel.SCAN_INTERVAL_TICKS + 1;
  private static final Vec3d SPOT = new Vec3d(2.5, 2.0, 6.5);
  private static final int LOOK_TICKS = SearchRoutine.TURNS * SearchRoutine.TURN_TICKS;

  private static SearchPlan plan(final TestContext context, final boolean follows) {
    final BlockPos home = context.getAbsolutePos(AwarenessKit.GUARD);
    return new SearchPlan() {
      @Override
      public BlockPos home() {
        return home;
      }

      @Override
      public boolean follows(final ServerPlayerEntity player) {
        return follows;
      }
    };
  }

  private static HuskEntity standingGuard(final TestContext context) {
    final HuskEntity guard = AwarenessKit.guard(context, AwarenessKit.GUARD);
    guard.setOnGround(true);
    return guard;
  }

  private static void assertHeading(
      final TestContext context, final HuskEntity guard, final BlockPos to, final String what) {
    final BlockPos target = guard.getNavigation().getTargetPos();
    context.assertTrue(to.equals(target), what + ": heading for " + target + ", not " + to);
  }

  private static void moveTo(final HuskEntity guard, final Vec3d to) {
    guard.refreshPositionAndAngles(to.x, to.y, to.z, guard.getYaw(), 0.0f);
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSearchGameTest.aWatcherWalksToTheSpotLooksFourWaysThenGoesHome",
      tickLimit = LOST + LOOK_TICKS + 20)
  public void aWatcherWalksToTheSpotLooksFourWaysThenGoesHome(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity guard = standingGuard(context);
    final Watcher watcher = Watcher.of(guard);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    final AwarenessSearchGoal goal = new AwarenessSearchGoal(guard, channel, plan(context, false));
    final Vec3d spot = context.getAbsolute(SPOT);
    context.runAtTick(
        START,
        () -> {
          channel.set(watcher, player, 80.0);
          channel.saw(watcher, player, spot);
          context.assertFalse(goal.canStart(), "no search while the player is in sight");
        });
    context.runAtTick(
        LOST,
        () -> {
          context.assertTrue(goal.canStart(), "a search once sight is lost");
          goal.start();
          goal.tick();
          assertHeading(context, guard, BlockPos.ofFloored(spot), "walks to the spot");
          moveTo(guard, spot);
          goal.tick();
          context.assertTrue(guard.getNavigation().isIdle(), "stands still at the spot");
          for (int tick = 1; tick < LOOK_TICKS; tick++) {
            goal.tick();
          }
          context.assertTrue(goal.shouldContinue(), "still looking around");
          goal.tick();
          goal.tick();
          assertHeading(context, guard, context.getAbsolutePos(AwarenessKit.GUARD), "walks home");
          moveTo(guard, Vec3d.ofBottomCenter(context.getAbsolutePos(AwarenessKit.GUARD)));
          goal.tick();
          context.assertFalse(goal.shouldContinue(), "the search ends at home");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSearchGameTest.aWatcherBelowHalfWayDoesNotSearch",
      tickLimit = LOST + 5)
  public void aWatcherBelowHalfWayDoesNotSearch(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity guard = standingGuard(context);
    final Watcher watcher = Watcher.of(guard);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    final AwarenessSearchGoal goal = new AwarenessSearchGoal(guard, channel, plan(context, false));
    context.runAtTick(
        START,
        () -> {
          channel.set(watcher, player, 40.0);
          channel.saw(watcher, player, context.getAbsolute(SPOT));
        });
    context.runAtTick(
        LOST,
        () -> {
          context.assertFalse(goal.canStart(), "too little awareness to search");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSearchGameTest.anAlertedFollowerWalksToThePlayerItCanSee",
      tickLimit = START + 5)
  public void anAlertedFollowerWalksToThePlayerItCanSee(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity guard = standingGuard(context);
    final Watcher watcher = Watcher.of(guard);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    final AwarenessSearchGoal goal = new AwarenessSearchGoal(guard, channel, plan(context, true));
    context.runAtTick(
        START,
        () -> {
          channel.hold(watcher, player, 100);
          channel.saw(watcher, player, context.getAbsolute(SPOT));
          context.assertTrue(goal.canStart(), "an alerted follower follows");
          goal.start();
          goal.tick();
          assertHeading(context, guard, player.getBlockPos(), "walks to where the player is now");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSearchGameTest.anAlertedWatcherThatMayNotFollowSearchesInstead",
      tickLimit = LOST + 5)
  public void anAlertedWatcherThatMayNotFollowSearchesInstead(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity guard = standingGuard(context);
    final Watcher watcher = Watcher.of(guard);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    final AwarenessSearchGoal goal = new AwarenessSearchGoal(guard, channel, plan(context, false));
    final Vec3d spot = context.getAbsolute(SPOT);
    context.runAtTick(
        START,
        () -> {
          channel.hold(watcher, player, 100);
          channel.saw(watcher, player, spot);
          context.assertFalse(goal.canStart(), "no follow, and still in sight");
        });
    context.runAtTick(
        LOST,
        () -> {
          context.assertTrue(goal.canStart(), "searches once out of sight");
          goal.start();
          goal.tick();
          assertHeading(context, guard, BlockPos.ofFloored(spot), "walks to the spot");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSearchGameTest.seeingThePlayerAgainEndsTheSearch",
      tickLimit = LOST + 5)
  public void seeingThePlayerAgainEndsTheSearch(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity guard = standingGuard(context);
    final Watcher watcher = Watcher.of(guard);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    final AwarenessSearchGoal goal = new AwarenessSearchGoal(guard, channel, plan(context, false));
    final Vec3d spot = context.getAbsolute(SPOT);
    context.runAtTick(
        START,
        () -> {
          channel.set(watcher, player, 80.0);
          channel.saw(watcher, player, spot);
        });
    context.runAtTick(
        LOST,
        () -> {
          goal.start();
          goal.tick();
          channel.saw(watcher, player, player.getPos());
          goal.tick();
          context.assertFalse(goal.shouldContinue(), "the player is back in sight");
          TestPlayers.finish(context, player);
        });
  }
}
