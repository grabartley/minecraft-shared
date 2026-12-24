package com.grahambartley.shared.testserver.gametest;

import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.testserver.mixin.KeepAliveAccessor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.packet.s2c.common.KeepAliveS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.CustomTestProvider;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.test.TestFunction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class ClientMovementGameTest implements FabricGameTest {

  private static final String YARD = "gb_test_server:grapple_yard";
  private static final String BATCH = "ClientMovementGameTest.";
  private static final Vec3d PLAYER_LANE = new Vec3d(1.5, 2.0, 3.5);
  private static final Vec3d STAND_LANE = new Vec3d(3.5, 2.0, 3.5);
  private static final int YARD_LENGTH = 26;
  private static final int YARD_WIDTH = 5;
  private static final int SETTLED = 5;
  private static final int COMPARED_TICKS = 40;
  private static final double CLOSE = 1.0E-4;
  private static final long KEEP_ALIVE = 42L;

  @CustomTestProvider
  public Collection<TestFunction> aPushedPlayerMovesExactlyAsTheGameMovesAnyoneElse() {
    return Stream.of(
            new Push("AlongStone", new Vec3d(0.0, 0.0, 0.5), Blocks.STONE, null),
            new Push("AlongIce", new Vec3d(0.0, 0.0, 0.5), Blocks.ICE, null),
            new Push("ThroughTheAir", new Vec3d(0.0, 0.8, 0.5), Blocks.STONE, null),
            new Push(
                "FallingSlowly",
                new Vec3d(0.0, 0.8, 0.5),
                Blocks.STONE,
                StatusEffects.SLOW_FALLING),
            new Push(
                "Levitating", new Vec3d(0.0, 0.0, 0.5), Blocks.STONE, StatusEffects.LEVITATION))
        .map(
            push ->
                new TestFunction(
                    BATCH + push.name(),
                    ("clientmovementgametest.apushedplayermovesasanyoneelse." + push.name())
                        .toLowerCase(Locale.ROOT),
                    YARD,
                    100,
                    0L,
                    true,
                    context -> assertMovesLikeAnArmorStand(context, push)))
        .toList();
  }

  @GameTest(templateName = YARD, batchId = BATCH + "aBlastThrowsThePlayer", tickLimit = 40)
  public void aBlastThrowsThePlayer(TestContext context) {
    ServerPlayerEntity player = join(context, PLAYER_LANE);
    Vec3d start = player.getPos();
    context.runAtTick(
        SETTLED,
        () ->
            context
                .getWorld()
                .createExplosion(
                    null, start.x, start.y, start.z - 1.0, 2.0F, World.ExplosionSourceType.NONE));
    context.runAtTick(
        30,
        () -> {
          context.assertTrue(player.getZ() > start.z + 1.0, "the blast throws the player away");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = YARD, batchId = BATCH + "aWallStopsAPushedPlayer", tickLimit = 40)
  public void aWallStopsAPushedPlayer(TestContext context) {
    BlockPos wall = BlockPos.ofFloored(PLAYER_LANE).south(2);
    context.setBlockState(wall, Blocks.STONE);
    ServerPlayerEntity player = join(context, PLAYER_LANE);
    context.runAtTick(SETTLED, () -> push(player, new Vec3d(0.0, 0.0, 2.0)));
    context.runAtTick(20, () -> assertStandsAgainst(context, player, wall));
  }

  @GameTest(
      templateName = YARD,
      batchId = BATCH + "aWallTakesTheSpeedOfAPlayerRisingPastIt",
      tickLimit = 60)
  public void aWallTakesTheSpeedOfAPlayerRisingPastIt(TestContext context) {
    BlockPos wall = BlockPos.ofFloored(PLAYER_LANE).south();
    context.setBlockState(wall, Blocks.STONE);
    ServerPlayerEntity player = join(context, PLAYER_LANE.subtract(0.0, 0.0, 0.5));
    context.runAtTick(SETTLED, () -> push(player, new Vec3d(0.0, 0.5, 0.5)));
    context.runAtTick(40, () -> assertStandsAgainst(context, player, wall));
  }

  @GameTest(templateName = YARD, batchId = BATCH + "aPushedPlayerSlidesUpOntoASlab", tickLimit = 40)
  public void aPushedPlayerSlidesUpOntoASlab(TestContext context) {
    BlockPos slab = BlockPos.ofFloored(PLAYER_LANE).south();
    context.setBlockState(slab, Blocks.STONE_SLAB);
    ServerPlayerEntity player = join(context, PLAYER_LANE);
    double floor = player.getY();
    context.runAtTick(SETTLED, () -> push(player, new Vec3d(0.0, 0.0, 0.5)));
    context.runAtTick(
        30,
        () -> {
          context.assertEquals(player.getY(), floor + 0.5, "the player stands on the slab");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = YARD, batchId = BATCH + "aTeleportEndsTheFlight", tickLimit = 40)
  public void aTeleportEndsTheFlight(TestContext context) {
    ServerPlayerEntity player = join(context, PLAYER_LANE);
    Vec3d target = player.getPos().add(0.0, 0.0, 10.0);
    context.runAtTick(SETTLED, () -> push(player, new Vec3d(0.0, 0.8, 0.5)));
    context.runAtTick(
        SETTLED + 4,
        () -> {
          context.assertTrue(player.getY() > target.y + 1.0, "the player is in the air");
          player.networkHandler.requestTeleport(target.x, target.y, target.z, 0.0F, 0.0F);
        });
    context.runAtTick(
        25,
        () -> {
          context.assertEquals(player.getPos(), target, "the old push does not go on");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = YARD, batchId = BATCH + "aPushOnSomeoneElseIsIgnored", tickLimit = 20)
  public void aPushOnSomeoneElseIsIgnored(TestContext context) {
    ServerPlayerEntity player = join(context, PLAYER_LANE);
    ArmorStandEntity other = context.spawnEntity(EntityType.ARMOR_STAND, STAND_LANE);
    Vec3d start = player.getPos();
    context.runAtTick(
        SETTLED,
        () ->
            player.networkHandler.sendPacket(
                new EntityVelocityUpdateS2CPacket(other.getId(), new Vec3d(0.0, 0.5, 0.5))));
    context.runAtTick(
        10,
        () -> {
          context.assertEquals(player.getPos(), start, "the player stays put");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = YARD, batchId = BATCH + "aKeepAliveIsAnswered", tickLimit = 20)
  public void aKeepAliveIsAnswered(TestContext context) {
    ServerPlayerEntity player = join(context, PLAYER_LANE);
    KeepAliveAccessor connection = (KeepAliveAccessor) player.networkHandler;
    context.runAtTick(
        SETTLED,
        () -> {
          connection.gbTestServer$setId(KEEP_ALIVE);
          connection.gbTestServer$setWaiting(true);
          player.networkHandler.sendPacket(new KeepAliveS2CPacket(KEEP_ALIVE));
        });
    context.runAtTick(
        SETTLED + 2,
        () -> {
          context.assertFalse(
              connection.gbTestServer$isWaiting(), "the server got its answer in time");
          context.assertFalse(player.isDisconnected(), "the player is still connected");
          TestPlayers.finish(context, player);
        });
  }

  private static void assertMovesLikeAnArmorStand(TestContext context, Push push) {
    for (int x = 0; x < YARD_WIDTH; x++) {
      for (int z = 0; z < YARD_LENGTH; z++) {
        context.setBlockState(new BlockPos(x, 1, z), push.floor());
      }
    }
    ServerPlayerEntity player = join(context, PLAYER_LANE);
    ArmorStandEntity stand = context.spawnEntity(EntityType.ARMOR_STAND, STAND_LANE);
    Track played = new Track(player);
    Track stood = new Track(stand);
    context.runAtTick(
        SETTLED,
        () -> {
          push.affect(player);
          push.affect(stand);
          push(player, push.velocity());
          stand.setVelocity(push.velocity());
          TestPlayers.beforeEachTick(
              player,
              () -> {
                played.record();
                stood.record();
              });
        });
    context.runAtTick(
        SETTLED + COMPARED_TICKS + 5,
        () -> {
          assertSameTrack(context, played.moves(), stood.moves());
          TestPlayers.finish(context, player);
        });
  }

  private static void assertSameTrack(TestContext context, List<Vec3d> played, List<Vec3d> stood) {
    context.assertTrue(
        Math.min(played.size(), stood.size()) >= COMPARED_TICKS, "both were pushed and moved");
    for (int tick = 0; tick < COMPARED_TICKS; tick++) {
      double apart = played.get(tick).distanceTo(stood.get(tick));
      context.assertTrue(
          apart < CLOSE,
          "tick " + tick + ": the player is at " + played.get(tick) + ", not " + stood.get(tick));
    }
  }

  private static void assertStandsAgainst(
      TestContext context, ServerPlayerEntity player, BlockPos wall) {
    BlockPos against = context.getAbsolutePos(wall);
    context.assertTrue(
        Math.abs(player.getBoundingBox().maxZ - against.getZ()) < CLOSE,
        "the player stops against the wall");
    context.assertEquals(player.getY(), (double) against.getY(), "the player is on the floor");
    TestPlayers.finish(context, player);
  }

  private static ServerPlayerEntity join(TestContext context, Vec3d relative) {
    return TestPlayers.join(context, TestPlayerSpec.at(relative).movingLikeItsClient());
  }

  private static void push(ServerPlayerEntity player, Vec3d velocity) {
    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player.getId(), velocity));
  }

  private record Push(
      String name, Vec3d velocity, Block floor, RegistryEntry<StatusEffect> effect) {

    void affect(LivingEntity target) {
      if (effect != null) {
        target.addStatusEffect(new StatusEffectInstance(effect, 200));
      }
    }
  }

  private static final class Track {

    private final Entity entity;
    private final Vec3d start;
    private final List<Vec3d> moves = new ArrayList<>();

    Track(Entity entity) {
      this.entity = entity;
      this.start = entity.getPos();
    }

    void record() {
      Vec3d moved = entity.getPos().subtract(start);
      if (!moves.isEmpty() || moved.lengthSquared() > 0.0) {
        moves.add(moved);
      }
    }

    List<Vec3d> moves() {
      return moves;
    }
  }
}
