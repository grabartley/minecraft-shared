package com.grahambartley.shared.testserver.awareness;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.AwarenessSearchGoal;
import com.grahambartley.shared.awareness.api.SearchPlan;
import com.grahambartley.shared.awareness.api.SearchRoutine;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ai.pathing.Path;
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

  private static void searchUntilHomeward(
      final TestContext context,
      final AwarenessSearchGoal goal,
      final HuskEntity guard,
      final Vec3d spot) {
    context.assertTrue(goal.canStart(), "searches once out of sight");
    goal.start();
    goal.tick();
    moveTo(guard, spot);
    for (int tick = 0; tick <= LOOK_TICKS + 1; tick++) {
      goal.tick();
    }
    context.assertTrue(goal.shouldContinue(), "walking home");
  }

  private static SearchPlan homeAt(final BlockPos home) {
    return new SearchPlan() {
      @Override
      public BlockPos home() {
        return home;
      }

      @Override
      public boolean follows(final ServerPlayerEntity player) {
        return false;
      }
    };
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
          context.assertTrue(goal.canStart(), "searches once out of sight");
          goal.start();
          goal.tick();
          context.assertTrue(goal.shouldContinue(), "searching");
          channel.saw(watcher, player, player.getPos());
          goal.tick();
          context.assertFalse(goal.shouldContinue(), "the player is back in sight");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSearchGameTest.aHomeThatCannotBeReachedStillEndsTheSearch",
      tickLimit = LOST + LOOK_TICKS + 20)
  public void aHomeThatCannotBeReachedStillEndsTheSearch(final TestContext context) {
    final BlockPos home = new BlockPos(7, 2, 1);
    for (int x = 6; x <= 8; x++) {
      for (int y = 2; y <= 4; y++) {
        for (int z = 0; z <= 2; z++) {
          context.setBlockState(new BlockPos(x, y, z), Blocks.STONE);
        }
      }
    }
    context.setBlockState(home, Blocks.AIR);
    context.setBlockState(home.up(), Blocks.AIR);
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity guard = standingGuard(context);
    final Watcher watcher = Watcher.of(guard);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    final AwarenessSearchGoal goal =
        new AwarenessSearchGoal(guard, channel, homeAt(context.getAbsolutePos(home)));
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
          searchUntilHomeward(context, goal, guard, spot);
          goal.tick();
          final Path path = guard.getNavigation().getCurrentPath();
          context.assertTrue(path != null && !path.reachesTarget(), "only a path that falls short");
          moveTo(guard, Vec3d.ofBottomCenter(path.getEnd().getBlockPos()));
          path.setCurrentNodeIndex(path.getLength());
          goal.tick();
          context.assertFalse(goal.shouldContinue(), "the search ends where the path ran out");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSearchGameTest.seeingThePlayerOnTheWayHomeEndsTheSearch",
      tickLimit = LOST + LOOK_TICKS + 20)
  public void seeingThePlayerOnTheWayHomeEndsTheSearch(final TestContext context) {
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
          searchUntilHomeward(context, goal, guard, spot);
          channel.saw(watcher, player, player.getPos());
          goal.tick();
          context.assertFalse(goal.shouldContinue(), "the player is back in sight");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSearchGameTest.losingThePlayerAgainOnTheWayHomeSearchesTheNewSpot",
      tickLimit = LOST + LOST + 20)
  public void losingThePlayerAgainOnTheWayHomeSearchesTheNewSpot(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity guard = standingGuard(context);
    final Watcher watcher = Watcher.of(guard);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    final AwarenessSearchGoal goal = new AwarenessSearchGoal(guard, channel, plan(context, false));
    final Vec3d spot = context.getAbsolute(SPOT);
    final Vec3d newSpot = context.getAbsolute(new Vec3d(5.5, 2.0, 2.5));
    context.runAtTick(
        START,
        () -> {
          channel.set(watcher, player, 80.0);
          channel.saw(watcher, player, spot);
        });
    context.runAtTick(
        LOST,
        () -> {
          searchUntilHomeward(context, goal, guard, spot);
          channel.set(watcher, player, 70.0);
          channel.saw(watcher, player, newSpot);
        });
    context.runAtTick(
        LOST + LOST,
        () -> {
          goal.tick();
          assertHeading(context, guard, BlockPos.ofFloored(newSpot), "walks to the new spot");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessSearchGameTest.ofTwoLostPlayersTheMoreSuspectedIsSearchedFor",
      tickLimit = LOST + 5)
  public void ofTwoLostPlayersTheMoreSuspectedIsSearchedFor(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final HuskEntity guard = standingGuard(context);
    final Watcher watcher = Watcher.of(guard);
    final ServerPlayerEntity alex = TestPlayers.join(context, AwarenessKit.PLAYER);
    final ServerPlayerEntity sam = TestPlayers.join(context, new BlockPos(2, 2, 1));
    final AwarenessSearchGoal goal = new AwarenessSearchGoal(guard, channel, plan(context, false));
    final Vec3d alexSpot = context.getAbsolute(SPOT);
    final Vec3d samSpot = context.getAbsolute(new Vec3d(5.5, 2.0, 2.5));
    context.runAtTick(
        START,
        () -> {
          channel.set(watcher, alex, 60.0);
          channel.saw(watcher, alex, alexSpot);
          channel.set(watcher, sam, 80.0);
          channel.saw(watcher, sam, samSpot);
        });
    context.runAtTick(
        LOST,
        () -> {
          context.assertTrue(goal.canStart(), "searches once both are out of sight");
          goal.start();
          goal.tick();
          assertHeading(context, guard, BlockPos.ofFloored(samSpot), "searches for Sam first");
          TestPlayers.finish(context, alex, sam);
        });
  }
}
