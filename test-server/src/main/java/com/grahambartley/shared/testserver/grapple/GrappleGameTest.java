package com.grahambartley.shared.testserver.grapple;

import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.grapple.api.GrappleEnding;
import com.grahambartley.shared.grapple.api.GrappleLedge;
import com.grahambartley.shared.grapple.api.GrapplePull;
import com.grahambartley.shared.grapple.api.Grapples;
import com.grahambartley.shared.grapple.network.PullEndedPayload;
import com.grahambartley.shared.grapple.network.PullStartedPayload;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.SharedConstants;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.CustomTestProvider;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.test.TestFunction;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class GrappleGameTest implements FabricGameTest {

  private static final String YARD = "gb_test_server:grapple_yard";
  private static final Vec3d START = new Vec3d(2.5, 2.0, 1.3);
  private static final BlockPos FAR_LEDGE = new BlockPos(2, 14, 22);
  private static final BlockPos HIGH_BLOCK = new BlockPos(2, 15, 10);
  private static final int SETTLED = 5;

  @GameTest(
      templateName = YARD,
      batchId = "GrappleGameTest.aPlayerIsPulledOntoALedge24BlocksAwayInUnderASecond")
  public void aPlayerIsPulledOntoALedge24BlocksAwayInUnderASecond(TestContext context) {
    context.setBlockState(FAR_LEDGE, Blocks.STONE);
    final ServerPlayerEntity player = joinFlying(context, START);
    context.runAtTick(
        SETTLED,
        () -> {
          final GrappleLedge ledge = lookAtTopOf(context, player, FAR_LEDGE).orElseThrow();
          final double away = player.getBoundingBox().getCenter().distanceTo(ledge.edge());
          context.assertTrue(away > 23.9, "the edge is 24 blocks away, not " + away);
          context.assertTrue(
              Grapples.start(player, GrappleFixtures.climb(ledge)), "the pull starts");
        });
    context.runAtTick(
        SETTLED + SharedConstants.TICKS_PER_SECOND - 1,
        () -> assertStandsOn(context, player, FAR_LEDGE));
    context.runAtTick(
        SETTLED + 2 * SharedConstants.TICKS_PER_SECOND,
        () -> {
          assertStandsOn(context, player, FAR_LEDGE);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = YARD,
      batchId = "GrappleGameTest.aPlayerIsPulledPastAGapOntoTheOtherSide")
  public void aPlayerIsPulledPastAGapOntoTheOtherSide(TestContext context) {
    final BlockPos near = new BlockPos(2, 9, 2);
    final BlockPos far = new BlockPos(2, 10, 16);
    context.setBlockState(near, Blocks.STONE);
    context.setBlockState(far, Blocks.STONE);
    final ServerPlayerEntity player = joinFlying(context, Vec3d.ofBottomCenter(near.up()));
    context.runAtTick(
        SETTLED,
        () -> {
          final GrappleLedge ledge = lookAtTopOf(context, player, far).orElseThrow();
          context.assertTrue(
              Grapples.start(player, GrappleFixtures.climb(ledge)), "the pull starts");
        });
    context.runAtTick(
        SETTLED + 2 * SharedConstants.TICKS_PER_SECOND,
        () -> {
          assertStandsOn(context, player, far);
          TestPlayers.finish(context, player);
        });
  }

  @CustomTestProvider
  public Collection<TestFunction> aPlayerIsPulledRoundTheEdgeOfARoof() {
    return Map.of(
            "from_the_side", new Vec3d(0.5, 2.0, 11.0),
            "from_close_below", new Vec3d(4.5, 2.0, 11.85))
        .entrySet()
        .stream()
        .map(
            start ->
                new TestFunction(
                    "GrappleGameTest.aPlayerIsPulledRoundTheEdgeOfARoof." + start.getKey(),
                    "grapplegametest.aplayerispulledroundtheedgeofaroof." + start.getKey(),
                    YARD,
                    100,
                    0L,
                    true,
                    context -> climbsOntoTheRoof(context, start.getValue())))
        .toList();
  }

  @GameTest(
      templateName = YARD,
      batchId = "GrappleGameTest.aPullShortOfItsTargetSparesOneLandingAndNoMore",
      tickLimit = 200)
  public void aPullShortOfItsTargetSparesOneLandingAndNoMore(TestContext context) {
    context.setBlockState(HIGH_BLOCK, Blocks.STONE);
    final ServerPlayerEntity player = joinFlying(context, START);
    final Vec3d target = Vec3d.ofCenter(context.getAbsolutePos(HIGH_BLOCK));
    context.runAtTick(
        SETTLED,
        () ->
            context.assertTrue(
                Grapples.start(player, GrappleFixtures.drag(context.getAbsolutePos(HIGH_BLOCK))),
                "the pull starts"));
    context
        .createTimedTaskRunner()
        .createAndAdd(
            () ->
                context.assertEquals(
                    GrappleFixtures.endingsOf(player),
                    List.of(GrappleEnding.ARRIVED),
                    "how it ended"))
        .createAndAdd(
            () -> {
              final double away = player.getBoundingBox().getCenter().distanceTo(target);
              context.assertTrue(away < 3.0, "the player stops near the target, not " + away);
              context.assertTrue(player.getY() > target.y - 4.0, "the player is high up");
            })
        .createAndAdd(() -> context.assertTrue(player.isOnGround(), "the player lands"))
        .createAndAdd(
            () ->
                context.assertEquals(
                    player.getHealth(), player.getMaxHealth(), "health after the spared landing"))
        .createAndAddReported(
            () -> {
              final Vec3d high = context.getAbsolute(new Vec3d(2.5, 12.0, 4.5));
              player.networkHandler.requestTeleport(high.x, high.y, high.z, 0.0F, 0.0F);
            })
        .createAndAdd(
            () ->
                context.assertTrue(
                    player.getHealth() < player.getMaxHealth(), "the next fall hurts"))
        .completeIfSuccessful();
  }

  @CustomTestProvider
  public Collection<TestFunction> aPullEnds() {
    final Map<GrappleEnding, BiConsumer<TestContext, ServerPlayerEntity>> causes =
        Map.of(
            GrappleEnding.SNEAKED, (context, player) -> player.setSneaking(true),
            GrappleEnding.TARGET_GONE,
                (context, player) -> context.setBlockState(HIGH_BLOCK, Blocks.AIR),
            GrappleEnding.DIED, (context, player) -> player.kill(),
            GrappleEnding.STOPPED, (context, player) -> Grapples.stop(player, GrappleFixtures.DRAG),
            GrappleEnding.REPLACED, (context, player) -> Grapples.start(player, slow(context)),
            GrappleEnding.LOGGED_OUT, (context, player) -> TestPlayers.leave(player),
            GrappleEnding.CHANGED_DIMENSION,
                (context, player) -> {
                  final ServerWorld nether = player.getServer().getWorld(World.NETHER);
                  player.teleport(nether, 0.5, 200.0, 0.5, 0.0F, 0.0F);
                },
            GrappleEnding.BLOCKED,
                (context, player) -> {
                  fill(context, 0, 6, 0, 4, 6, 4);
                  fill(context, 0, 1, 4, 4, 5, 4);
                });
    return causes.entrySet().stream()
        .map(
            cause ->
                new TestFunction(
                    "GrappleGameTest.aPullEnds." + cause.getKey(),
                    "grapplegametest.apullends." + cause.getKey().name().toLowerCase(),
                    YARD,
                    200,
                    0L,
                    true,
                    context -> endsWith(context, cause.getKey(), cause.getValue())))
        .toList();
  }

  @GameTest(templateName = YARD, batchId = "GrappleGameTest.onlyALedgeWithRoomOnTopCanBeUsed")
  public void onlyALedgeWithRoomOnTopCanBeUsed(TestContext context) {
    final BlockPos block = new BlockPos(2, 8, 12);
    context.setBlockState(block, Blocks.STONE);
    final ServerPlayerEntity player = joinFlying(context, START);
    context.runAtTick(
        SETTLED,
        () -> {
          final GrappleLedge open = lookAtTopOf(context, player, block).orElseThrow();
          context.assertEquals(
              open.standing(),
              Vec3d.ofBottomCenter(context.getAbsolutePos(block.up())),
              "where the player would stand");
          context.assertTrue(GrappleLedge.lookedAt(player, 5.0).isEmpty(), "too far away");

          context.setBlockState(block.up(3), Blocks.STONE);
          context.assertTrue(
              lookAtTopOf(context, player, block).isPresent(), "two clear blocks are enough");

          context.setBlockState(block.up(2), Blocks.STONE);
          context.assertTrue(
              lookAtTopOf(context, player, block).isEmpty(), "one clear block is not");

          context.setBlockState(block.up(2), Blocks.AIR);
          context.setBlockState(block.north(), Blocks.WATER);
          context.assertTrue(
              lookAtTopOf(context, player, block).isPresent(), "water in the way does not hide it");
          context.setBlockState(block.north(), Blocks.AIR);

          for (final BlockState thin :
              List.of(
                  Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.SOUTH),
                  Blocks.OAK_TRAPDOOR
                      .getDefaultState()
                      .with(TrapdoorBlock.OPEN, true)
                      .with(TrapdoorBlock.FACING, Direction.SOUTH))) {
            context.setBlockState(block, thin);
            context.assertTrue(
                lookAtTopOf(context, player, block).isEmpty(), "nothing to stand on: " + thin);
          }
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = YARD, batchId = "GrappleGameTest.aLedgeIsNotUsedFromBehind")
  public void aLedgeIsNotUsedFromBehind(TestContext context) {
    final BlockPos wall = new BlockPos(2, 2, 8);
    fill(context, 0, 2, 8, 4, 2, 8);
    final ServerPlayerEntity player = joinFlying(context, START);
    context.runAtTick(
        SETTLED,
        () -> {
          player.lookAt(EntityAnchor.EYES, Vec3d.ofCenter(context.getAbsolutePos(wall), 0.99));
          context.assertTrue(
              GrappleLedge.lookedAt(player, GrappleFixtures.CLIMB_RANGE).isPresent(),
              "the side in front is open");
          context.setBlockState(wall.north(), Blocks.STONE_SLAB);
          context.assertTrue(
              GrappleLedge.lookedAt(player, GrappleFixtures.CLIMB_RANGE).isEmpty(),
              "only the side behind is open");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = YARD, batchId = "GrappleGameTest.aPlayerIsPulledUpTheSideTheyLookAt")
  public void aPlayerIsPulledUpTheSideTheyLookAt(TestContext context) {
    final BlockPos block = new BlockPos(1, 11, 10);
    context.setBlockState(block, Blocks.STONE);
    fill(context, 3, 2, 10, 3, 14, 11);
    final ServerPlayerEntity player = joinFlying(context, new Vec3d(4.5, 2.0, 8.5));
    context.runAtTick(
        SETTLED,
        () ->
            context.assertTrue(
                Grapples.start(
                    player,
                    GrappleFixtures.climb(lookAtTopOf(context, player, block).orElseThrow())),
                "the pull starts"));
    context
        .createTimedTaskRunner()
        .createAndAdd(() -> assertStandsOn(context, player, block))
        .createAndAddReported(() -> TestPlayers.leave(player))
        .completeIfSuccessful();
  }

  @GameTest(templateName = YARD, batchId = "GrappleGameTest.aPullDownOntoALedgeDoesNotHurt")
  public void aPullDownOntoALedgeDoesNotHurt(TestContext context) {
    final BlockPos high = new BlockPos(2, 14, 2);
    final BlockPos low = new BlockPos(2, 2, 12);
    context.setBlockState(high, Blocks.STONE);
    context.setBlockState(low, Blocks.STONE);
    final ServerPlayerEntity player = joinFlying(context, Vec3d.ofBottomCenter(high.up()));
    context.runAtTick(
        SETTLED,
        () -> {
          final GrappleLedge ledge = lookAtTopOf(context, player, low).orElseThrow();
          context.assertTrue(
              Grapples.start(
                  player, GrapplePull.onto(GrappleFixtures.CLIMB, ledge, 2.0, 0.5, 24.0)),
              "the pull starts");
        });
    context.runAtTick(
        SETTLED + 2 * SharedConstants.TICKS_PER_SECOND,
        () -> {
          assertStandsOn(context, player, low);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = YARD,
      batchId = "GrappleGameTest.aPullStoppedEarlySparesTheFall",
      tickLimit = 200)
  public void aPullStoppedEarlySparesTheFall(TestContext context) {
    context.setBlockState(HIGH_BLOCK, Blocks.STONE);
    final ServerPlayerEntity player = joinFlying(context, START);
    final double high = context.getAbsolute(new Vec3d(0.0, 9.0, 0.0)).y;
    context.runAtTick(
        SETTLED,
        () -> Grapples.start(player, GrappleFixtures.drag(context.getAbsolutePos(HIGH_BLOCK))));
    context
        .createTimedTaskRunner()
        .createAndAdd(() -> context.assertTrue(player.getY() > high, "the player is high up"))
        .createAndAddReported(() -> Grapples.stop(player, GrappleFixtures.DRAG))
        .createAndAdd(() -> assertLandedUnhurt(context, player, GrappleEnding.STOPPED))
        .createAndAddReported(() -> TestPlayers.leave(player))
        .completeIfSuccessful();
  }

  @GameTest(
      templateName = YARD,
      batchId = "GrappleGameTest.aPlayerIsNotStoodOnATrapdoorThatOpens",
      tickLimit = 200)
  public void aPlayerIsNotStoodOnATrapdoorThatOpens(TestContext context) {
    final BlockPos block = new BlockPos(2, 11, 10);
    final BlockState shut =
        Blocks.OAK_TRAPDOOR
            .getDefaultState()
            .with(TrapdoorBlock.FACING, Direction.SOUTH)
            .with(TrapdoorBlock.HALF, BlockHalf.TOP);
    context.setBlockState(block, shut);
    final ServerPlayerEntity player = joinFlying(context, START);
    context.runAtTick(
        SETTLED,
        () -> {
          final GrappleLedge ledge = lookAtTopOf(context, player, block).orElseThrow();
          context.assertTrue(
              Grapples.start(player, GrappleFixtures.climb(ledge)), "the pull starts");
          context.setBlockState(block, shut.with(TrapdoorBlock.OPEN, true));
        });
    context
        .createTimedTaskRunner()
        .createAndAdd(
            () ->
                context.assertEquals(
                    GrappleFixtures.endingsOf(player),
                    List.of(GrappleEnding.BLOCKED),
                    "how it ended"))
        .createAndAddReported(() -> TestPlayers.leave(player))
        .completeIfSuccessful();
  }

  @GameTest(templateName = YARD, batchId = "GrappleGameTest.aRidingPlayerIsNotPulled")
  public void aRidingPlayerIsNotPulled(TestContext context) {
    context.setBlockState(HIGH_BLOCK, Blocks.STONE);
    final ServerPlayerEntity player = joinFlying(context, START);
    final BoatEntity boat = context.spawnEntity(EntityType.BOAT, START);
    context.runAtTick(
        SETTLED,
        () -> {
          context.assertTrue(player.startRiding(boat, true), "the player rides");
          context.assertFalse(Grapples.start(player, slow(context)), "the pull starts");
          player.stopRiding();
          context.assertTrue(Grapples.start(player, slow(context)), "the pull starts on foot");
          player.startRiding(boat, true);
        });
    context
        .createTimedTaskRunner()
        .createAndAdd(
            () ->
                context.assertEquals(
                    GrappleFixtures.endingsOf(player),
                    List.of(GrappleEnding.BLOCKED),
                    "how it ended"))
        .createAndAddReported(() -> TestPlayers.leave(player))
        .completeIfSuccessful();
  }

  @GameTest(
      templateName = YARD,
      batchId = "GrappleGameTest.everyoneWatchingIsToldWhenAPullStartsAndEnds",
      tickLimit = 200)
  public void everyoneWatchingIsToldWhenAPullStartsAndEnds(TestContext context) {
    context.setBlockState(HIGH_BLOCK, Blocks.STONE);
    final Identifier[] channels = {PullStartedPayload.ID.id(), PullEndedPayload.ID.id()};
    final ServerPlayerEntity player = joinFlying(context, START, channels);
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(new BlockPos(1, 1, 5)).declaring(channels));
    TestPlayers.beforeEachTick(watcher, () -> ClientActions.watchSurroundings(watcher));
    final PullStartedPayload started =
        new PullStartedPayload(
            player.getId(),
            GrappleFixtures.DRAG,
            Vec3d.ofCenter(context.getAbsolutePos(HIGH_BLOCK)));

    context.runAtTick(SETTLED, () -> Grapples.start(player, slow(context)));
    context
        .createTimedTaskRunner()
        .createAndAdd(
            () -> {
              assertTold(context, player, started);
              assertTold(context, watcher, started);
            })
        .createAndAddReported(() -> Grapples.stop(player, GrappleFixtures.DRAG))
        .createAndAdd(
            () -> {
              for (final ServerPlayerEntity told : List.of(player, watcher)) {
                context.assertEquals(
                    ReceivedPackets.payloads(told, PullEndedPayload.class),
                    List.of(new PullEndedPayload(player.getId())),
                    "told of the end");
              }
              TestPlayers.leave(player, watcher);
            })
        .completeIfSuccessful();
  }

  private static ServerPlayerEntity joinFlying(
      final TestContext context, final Vec3d relative, final Identifier... channels) {
    return TestPlayers.join(
        context,
        TestPlayerSpec.at(relative)
            .declaring(channels)
            .withoutJoinProtection()
            .movingLikeItsClient());
  }

  private static void assertLandedUnhurt(
      final TestContext context, final ServerPlayerEntity player, final GrappleEnding ending) {
    context.assertEquals(GrappleFixtures.endingsOf(player), List.of(ending), "how it ended");
    context.assertTrue(player.isOnGround(), "the player lands");
    context.assertEquals(player.getHealth(), player.getMaxHealth(), "health");
  }

  private static void climbsOntoTheRoof(final TestContext context, final Vec3d from) {
    fill(context, 0, 11, 12, 4, 11, 15);
    final BlockPos edge = new BlockPos(4, 11, 12);
    final ServerPlayerEntity player = joinFlying(context, from);
    context.runAtTick(
        SETTLED,
        () -> {
          final GrappleLedge ledge = lookAtTopOf(context, player, edge).orElseThrow();
          context.assertTrue(
              Grapples.start(player, GrappleFixtures.climb(ledge)), "the pull starts");
        });
    context
        .createTimedTaskRunner()
        .createAndAdd(() -> assertStandsOn(context, player, edge))
        .createAndAddReported(() -> TestPlayers.leave(player))
        .completeIfSuccessful();
  }

  private static void endsWith(
      final TestContext context,
      final GrappleEnding ending,
      final BiConsumer<TestContext, ServerPlayerEntity> cause) {
    context.setBlockState(HIGH_BLOCK, Blocks.STONE);
    final ServerPlayerEntity player = joinFlying(context, START);
    context.runAtTick(
        SETTLED,
        () -> context.assertTrue(Grapples.start(player, slow(context)), "the pull starts"));
    context.runAtTick(
        SETTLED * 2,
        () -> {
          context.assertTrue(Grapples.current(player).isPresent(), "the pull is running");
          cause.accept(context, player);
        });
    context
        .createTimedTaskRunner()
        .createAndAdd(
            () -> {
              context.assertEquals(
                  GrappleFixtures.endingsOf(player), List.of(ending), "how it ended");
              context.assertEquals(
                  Grapples.current(player).isPresent(),
                  ending == GrappleEnding.REPLACED,
                  "a pull is running");
            })
        .completeIfSuccessful();
  }

  private static void fill(
      final TestContext context,
      final int fromX,
      final int fromY,
      final int fromZ,
      final int toX,
      final int toY,
      final int toZ) {
    BlockPos.iterate(fromX, fromY, fromZ, toX, toY, toZ)
        .forEach(pos -> context.setBlockState(pos, Blocks.STONE));
  }

  private static GrapplePull slow(final TestContext context) {
    return GrapplePull.shortOf(
        GrappleFixtures.DRAG, context.getAbsolutePos(HIGH_BLOCK), 0.15, 0.05, 32.0);
  }

  private static Optional<GrappleLedge> lookAtTopOf(
      final TestContext context, final ServerPlayerEntity player, final BlockPos block) {
    player.lookAt(EntityAnchor.EYES, Vec3d.of(context.getAbsolutePos(block)).add(0.5, 0.95, 0.0));
    return GrappleLedge.lookedAt(player, GrappleFixtures.CLIMB_RANGE);
  }

  private static void assertStandsOn(
      final TestContext context, final ServerPlayerEntity player, final BlockPos block) {
    context.assertEquals(
        GrappleFixtures.endingsOf(player), List.of(GrappleEnding.ARRIVED), "how it ended");
    final Vec3d standing = Vec3d.ofBottomCenter(context.getAbsolutePos(block.up()));
    context.assertTrue(
        player.getPos().distanceTo(standing) < 0.1,
        "the player stands at " + standing + ", not " + player.getPos());
    context.assertEquals(player.getHealth(), player.getMaxHealth(), "health");
  }

  private static void assertTold(
      final TestContext context, final ServerPlayerEntity told, final PullStartedPayload started) {
    context.assertEquals(
        ReceivedPackets.payloads(told, PullStartedPayload.class),
        List.of(started),
        "told of the start");
  }
}
