package com.grahambartley.shared.testserver.awareness;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.Gaze;
import com.grahambartley.shared.awareness.api.NoticeRate;
import com.grahambartley.shared.awareness.api.SightRange;
import com.grahambartley.shared.awareness.api.ViewCone;
import com.grahambartley.shared.awareness.api.WatcherSight;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class AwarenessWatcherSightGameTest implements FabricGameTest {

  private static final float TOWARD_PLAYER = 135.0f;
  private static final float AWAY_FROM_PLAYER = -45.0f;
  private static final double RANGE = SightRange.FULL;

  private static HuskEntity guardFacing(final TestContext context, final float yaw) {
    final HuskEntity husk = AwarenessKit.guard(context, AwarenessKit.GUARD);
    husk.setYaw(yaw);
    husk.setHeadYaw(yaw);
    husk.setBodyYaw(yaw);
    husk.setPitch(0.0f);
    return husk;
  }

  private static boolean sees(final HuskEntity guard, final ServerPlayerEntity player) {
    return WatcherSight.player(
            AwarenessFixtures.shown(), Gaze.of(guard), ViewCone.EYES, player, RANGE)
        .isPresent();
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessWatcherSightGameTest.aWatcherSeesAPlayerInFrontOfIt")
  public void aWatcherSeesAPlayerInFrontOfIt(final TestContext context) {
    final HuskEntity guard = guardFacing(context, TOWARD_PLAYER);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.assertTrue(sees(guard, player), "a player in front of the guard");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessWatcherSightGameTest.aWatcherDoesNotSeeAPlayerBehindIt")
  public void aWatcherDoesNotSeeAPlayerBehindIt(final TestContext context) {
    final HuskEntity guard = guardFacing(context, AWAY_FROM_PLAYER);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.assertFalse(sees(guard, player), "a player behind the guard");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessWatcherSightGameTest.aWallHidesBothEyesAndFeet")
  public void aWallHidesBothEyesAndFeet(final TestContext context) {
    for (int x = 0; x < 9; x++) {
      context.setBlockState(new BlockPos(x, 2, 4), Blocks.STONE);
      context.setBlockState(new BlockPos(x, 3, 4), Blocks.STONE);
      context.setBlockState(new BlockPos(x, 4, 4), Blocks.STONE);
    }
    final HuskEntity guard = guardFacing(context, TOWARD_PLAYER);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.assertFalse(sees(guard, player), "a player behind a wall");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessWatcherSightGameTest.feetInViewAreEnoughWhenTheEyesAreHidden")
  public void feetInViewAreEnoughWhenTheEyesAreHidden(final TestContext context) {
    for (int x = 0; x < 9; x++) {
      context.setBlockState(new BlockPos(x, 3, 4), Blocks.STONE);
      context.setBlockState(new BlockPos(x, 4, 4), Blocks.STONE);
    }
    final HuskEntity guard = guardFacing(context, TOWARD_PLAYER);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    final Gaze gaze = new Gaze(context.getAbsolute(new Vec3d(7.5, 2.3, 7.5)), TOWARD_PLAYER, 0.0f);
    context.assertTrue(
        WatcherSight.player(AwarenessFixtures.shown(), gaze, ViewCone.EYES, player, RANGE)
            .isPresent(),
        "feet seen under a ledge");
    context.assertFalse(sees(guard, player), "the guard's own eyes are above the ledge");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessWatcherSightGameTest.aCreativePlayerIsNeverSeen")
  public void aCreativePlayerIsNeverSeen(final TestContext context) {
    final HuskEntity guard = guardFacing(context, TOWARD_PLAYER);
    final ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(AwarenessKit.PLAYER).creative());
    context.assertFalse(sees(guard, player), "a creative player");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessWatcherSightGameTest.aPlayerOutOfRangeIsNotSeen")
  public void aPlayerOutOfRangeIsNotSeen(final TestContext context) {
    final HuskEntity guard = guardFacing(context, TOWARD_PLAYER);
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.assertFalse(
        WatcherSight.player(
                AwarenessFixtures.shown(),
                Gaze.of(guard),
                ViewCone.EYES,
                player,
                SightRange.INVISIBLE)
            .isPresent(),
        "a player farther than the range");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessWatcherSightGameTest.theRangeFollowsWhatThePlayerIsDoing")
  public void theRangeFollowsWhatThePlayerIsDoing(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, AwarenessKit.PLAYER);
    context.assertEquals(SightRange.of(RANGE, player), RANGE, "standing");
    player.setSneaking(true);
    context.assertEquals(SightRange.of(RANGE, player), SightRange.SNEAKING, "sneaking");
    player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 100));
    context.assertEquals(SightRange.of(RANGE, player), SightRange.INVISIBLE, "invisible");
    player.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 100));
    context.assertEquals(SightRange.of(RANGE, player), SightRange.FULL, "glowing");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessWatcherSightGameTest.aPathIsSeenWhereAnyOfItIsInView")
  public void aPathIsSeenWhereAnyOfItIsInView(final TestContext context) {
    final AwarenessChannel channel = AwarenessFixtures.shown();
    final Gaze gaze = new Gaze(context.getAbsolute(new Vec3d(4.5, 2.5, 1.5)), 0.0f, 0.0f);
    final Vec3d left = context.getAbsolute(new Vec3d(8.5, 2.5, 1.0));
    final Vec3d right = context.getAbsolute(new Vec3d(0.5, 2.5, 7.5));
    final Vec3d behind = context.getAbsolute(new Vec3d(0.5, 2.5, 1.0));
    context.assertFalse(
        WatcherSight.point(channel, context.getWorld(), gaze, ViewCone.LENS, left, RANGE)
            .isPresent(),
        "one end is outside the lens");
    context.assertTrue(
        WatcherSight.path(channel, context.getWorld(), gaze, ViewCone.LENS, left, right, RANGE)
            .isPresent(),
        "the path crosses the lens");
    context.assertFalse(
        WatcherSight.path(channel, context.getWorld(), gaze, ViewCone.LENS, left, behind, RANGE)
            .isPresent(),
        "a path that stays outside the lens");
    context.complete();
  }

  @GameTest(
      templateName = AwarenessKit.ARENA,
      batchId = "AwarenessWatcherSightGameTest.lightIsDarkInASealedBoxAndFallsOneABlockFromALamp")
  public void lightIsDarkInASealedBoxAndFallsOneABlockFromALamp(final TestContext context) {
    final Vec3d dark = sealedBox(context, 2);
    final Vec3d lit = sealedBox(context, 6);
    context.setBlockState(new BlockPos(6, 1, 4), Blocks.GLOWSTONE);
    context.runAtEveryTick(
        () -> {
          if (NoticeRate.lightAt(context.getWorld(), dark) == 0
              && NoticeRate.lightAt(context.getWorld(), lit) == 14) {
            context.complete();
          }
        });
  }

  private static Vec3d sealedBox(final TestContext context, final int centreX) {
    for (int x = centreX - 1; x <= centreX + 1; x++) {
      for (int y = 1; y <= 3; y++) {
        for (int z = 3; z <= 5; z++) {
          context.setBlockState(new BlockPos(x, y, z), Blocks.STONE);
        }
      }
    }
    context.setBlockState(new BlockPos(centreX, 2, 4), Blocks.AIR);
    return context.getAbsolute(new Vec3d(centreX + 0.5, 2.5, 4.5));
  }
}
