package com.grahambartley.shared.testserver.gametest;

import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.AfterBatch;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

public final class TestPlayersGameTest implements FabricGameTest {

  private static final String LEAVES_AT_THE_END =
      "TestPlayersGameTest.aPlayerLeavesWhenItsTestEnds";

  private static final String RESPAWNS = "TestPlayersGameTest.aRespawnedPlayerIsStillATestPlayer";

  private static UUID leftAtTheEnd;
  private static UUID respawnedPlayer;
  private static final Set<UUID> DISCONNECTED = new HashSet<>();

  static {
    ServerPlayConnectionEvents.DISCONNECT.register(
        (handler, server) -> DISCONNECTED.add(handler.player.getUuid()));
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.aJoinedPlayerIsConnectedInSurvivalOnTheSpot")
  public void aJoinedPlayerIsConnectedInSurvivalOnTheSpot(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);

    context.assertTrue(
        players(context).getPlayer(player.getUuid()) == player, "the player is on the server");
    context.assertTrue(player.networkHandler != null, "the player has a network connection");
    context.assertEquals(player.interactionManager.getGameMode(), GameMode.SURVIVAL, "game mode");
    context.assertEquals(
        player.getPos(),
        Vec3d.ofBottomCenter(context.getAbsolutePos(PlayerArena.STAND)),
        "the player stands on the middle of the block");
    context.assertTrue(player.isOnGround(), "the player stands on the floor");
    context.assertEquals(player.getYaw(), 0.0F, "the player faces south");
    context.assertTrue(
        player.getGameProfile().getName().startsWith("gb-test-"), "the player has a test name");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.aSpecSetsTheNameModeFacingAndOperator")
  public void aSpecSetsTheNameModeFacingAndOperator(TestContext context) {
    ServerPlayerEntity player =
        TestPlayers.join(
            context,
            TestPlayerSpec.at(new Vec3d(4.25, 2.0, 4.75))
                .named("Alex")
                .creative()
                .facing(Direction.EAST)
                .operator());

    context.assertEquals(player.getGameProfile().getName(), "Alex", "name");
    context.assertEquals(player.interactionManager.getGameMode(), GameMode.CREATIVE, "game mode");
    context.assertEquals(
        Direction.fromRotation(player.getYaw()), Direction.EAST, "the player faces east");
    context.assertEquals(
        player.getPos(), context.getAbsolute(new Vec3d(4.25, 2.0, 4.75)), "exact position");
    context.assertTrue(players(context).isOperator(player.getGameProfile()), "operator");
    context.assertTrue(player.hasPermissionLevel(TestPlayers.OPERATOR_LEVEL), "permission");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.setOperatorGrantsAndTakesBackOperator")
  public void setOperatorGrantsAndTakesBackOperator(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    context.assertFalse(player.hasPermissionLevel(1), "a new player is not an operator");

    TestPlayers.setOperator(player, true);
    context.assertTrue(player.hasPermissionLevel(TestPlayers.OPERATOR_LEVEL), "made operator");
    context.assertFalse(
        savedOperators(context).contains(player.getUuidAsString()),
        "the operator is never written to ops.json");

    TestPlayers.setOperator(player, false);
    context.assertFalse(player.hasPermissionLevel(1), "no longer an operator");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.setOperatorLevelGrantsThatLevelAndNoMore")
  public void setOperatorLevelGrantsThatLevelAndNoMore(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);

    TestPlayers.setOperatorLevel(player, 2);
    context.assertTrue(player.hasPermissionLevel(2), "the level asked for");
    context.assertFalse(player.hasPermissionLevel(3), "nothing above it");
    context.assertFalse(
        savedOperators(context).contains(player.getUuidAsString()),
        "the operator is never written to ops.json");

    TestPlayers.setOperator(player, false);
    context.assertFalse(player.hasPermissionLevel(1), "no longer an operator");

    TestPlayers.setOperatorLevel(player, 2);
    TestPlayers.leave(player);
    context.assertFalse(
        players(context).isOperator(player.getGameProfile()), "leaving clears the entry");
    context.complete();
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.aNewPlayerCannotBeHurtUntilJoinProtectionEnds",
      tickLimit = TestPlayers.READY + 5)
  public void aNewPlayerCannotBeHurtUntilJoinProtectionEnds(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    context.assertFalse(hurt(context, player), "a player who just joined is protected");
    context.runAtTick(
        TestPlayers.READY - 1,
        () -> context.assertFalse(hurt(context, player), "still protected the tick before"));
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          context.assertTrue(hurt(context, player), "READY is the first tick it can be hurt");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.aPlayerWithoutJoinProtectionCanBeHurtAtOnce")
  public void aPlayerWithoutJoinProtectionCanBeHurtAtOnce(TestContext context) {
    ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).withoutJoinProtection());
    context.assertTrue(hurt(context, player), "the player is hurt straight away");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.aPlayerMovedByItsClientIsPushedAndLands",
      tickLimit = 60)
  public void aPlayerMovedByItsClientIsPushedAndLands(TestContext context) {
    ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).movingLikeItsClient());
    Vec3d start = player.getPos();
    double[] highest = {start.y};
    TestPlayers.beforeEachTick(player, () -> highest[0] = Math.max(highest[0], player.getY()));
    context.runAtTick(
        5,
        () -> {
          context.assertEquals(player.getPos(), start, "a player nobody pushes stays put");
          player.setVelocity(0.1, 0.4, 0.0);
          player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
          ReceivedPackets.forget(player);
        });
    context.runAtTick(
        40,
        () -> {
          context.assertTrue(highest[0] > start.y + 0.5, "the push lifts the player");
          context.assertEquals(player.getY(), start.y, "the player lands on the floor again");
          context.assertTrue(player.isOnGround(), "the player stands");
          context.assertTrue(player.getX() > start.x + 0.5, "the player drifts along the push");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.aJoinedPlayerTicksAndRunsItsActionsEachTick",
      tickLimit = 20)
  public void aJoinedPlayerTicksAndRunsItsActionsEachTick(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    AtomicInteger runs = new AtomicInteger();
    long joinedAt = context.getWorld().getTime();
    TestPlayers.beforeEachTick(player, runs::incrementAndGet);
    ReceivedPackets.forget(player);

    context.runAtTick(
        5,
        () -> {
          context.assertEquals(
              (long) runs.get(),
              context.getWorld().getTime() - joinedAt,
              "the action runs once for each server tick since the player joined");
          context.assertFalse(
              ReceivedPackets.ofType(player, HealthUpdateS2CPacket.class).isEmpty(),
              "the player ticked and told its client about its health");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.aPlayerWithoutPlayerTickStillRunsItsActions",
      tickLimit = 20)
  public void aPlayerWithoutPlayerTickStillRunsItsActions(TestContext context) {
    ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).withoutPlayerTick());
    AtomicInteger runs = new AtomicInteger();
    long joinedAt = context.getWorld().getTime();
    TestPlayers.beforeEachTick(player, runs::incrementAndGet);
    ReceivedPackets.forget(player);

    context.runAtTick(
        5,
        () -> {
          context.assertEquals(
              (long) runs.get(),
              context.getWorld().getTime() - joinedAt,
              "the action still runs once for each server tick");
          context.assertTrue(
              ReceivedPackets.ofType(player, HealthUpdateS2CPacket.class).isEmpty(),
              "the player did not tick, so it sent no health update");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.leaveDisconnectsThePlayerAsInARealGame")
  public void leaveDisconnectsThePlayerAsInARealGame(TestContext context) {
    ServerPlayerEntity leaving = TestPlayers.join(context, PlayerArena.STAND);
    ServerPlayerEntity staying = TestPlayers.join(context, PlayerArena.BESIDE);
    ReceivedPackets.forget(staying);

    TestPlayers.leave(leaving);
    TestPlayers.leave(leaving);

    context.assertTrue(players(context).getPlayer(leaving.getUuid()) == null, "the player left");
    context.assertTrue(leaving.isRemoved(), "the player is out of the world");
    context.assertTrue(
        DISCONNECTED.contains(leaving.getUuid()), "Fabric's disconnect event fired for the player");
    context.assertTrue(
        ReceivedPackets.chatKeys(staying).contains("multiplayer.player.left"),
        "the other player is told, as in a real disconnect");
    context.assertTrue(
        players(context).getPlayer(staying.getUuid()) == staying, "the other player stays");
    TestPlayers.finish(context, staying);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.joiningWithAnIdAlreadyOnTheServerIsRefused")
  public void joiningWithAnIdAlreadyOnTheServerIsRefused(TestContext context) {
    UUID id = UUID.randomUUID();
    ServerPlayerEntity first =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).withId(id));
    try {
      TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.BESIDE).withId(id));
      context.assertTrue(false, "a second player with the same id is refused");
    } catch (IllegalArgumentException expected) {
      context.assertEquals(
          expected.getMessage(),
          "A player with the id " + id + " is already on the server",
          "the refusal says why");
    }
    context.assertTrue(players(context).getPlayer(id) == first, "the first player stays");
    TestPlayers.finish(context, first);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.leaveTakesBackOperator")
  public void leaveTakesBackOperator(TestContext context) {
    ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).operator());
    TestPlayers.leave(player);
    context.assertFalse(
        players(context).isOperator(player.getGameProfile()), "the operator entry is removed");
    context.complete();
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.leaveAllRemovesEveryTestPlayer")
  public void leaveAllRemovesEveryTestPlayer(TestContext context) {
    ServerPlayerEntity first = TestPlayers.join(context, PlayerArena.STAND);
    ServerPlayerEntity second = TestPlayers.join(context, PlayerArena.BESIDE);

    TestPlayers.leaveAll(context.getWorld().getServer());

    context.assertTrue(players(context).getPlayer(first.getUuid()) == null, "the first left");
    context.assertTrue(players(context).getPlayer(second.getUuid()) == null, "the second left");
    context.complete();
  }

  @GameTest(templateName = PlayerArena.TEMPLATE, batchId = LEAVES_AT_THE_END)
  public void aPlayerLeavesWhenItsTestEnds(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    leftAtTheEnd = player.getUuid();
    context.complete();
  }

  @AfterBatch(batchId = LEAVES_AT_THE_END)
  public void thePlayerIsGoneAfterItsTest(ServerWorld world) {
    if (world.getServer().getPlayerManager().getPlayer(leftAtTheEnd) != null) {
      throw new IllegalStateException(
          "A test player was still on the server after its test passed without calling leave");
    }
  }

  @GameTest(templateName = PlayerArena.TEMPLATE, batchId = RESPAWNS, tickLimit = 20)
  public void aRespawnedPlayerIsStillATestPlayer(TestContext context) {
    ServerPlayerEntity joined =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).withoutJoinProtection());
    joined.kill();
    ServerPlayerEntity respawned = ClientActions.respawn(joined);
    context.assertTrue(respawned != joined, "the respawn made a new player entity");
    context.assertTrue(
        players(context).getPlayer(respawned.getUuid()) == respawned,
        "the server knows the player by its new entity");
    respawnedPlayer = respawned.getUuid();
    AtomicInteger runs = new AtomicInteger();
    long respawnedAt = context.getWorld().getTime();
    TestPlayers.beforeEachTick(respawned, runs::incrementAndGet);
    ReceivedPackets.forget(respawned);

    context.runAtTick(
        5,
        () -> {
          context.assertEquals(
              (long) runs.get(),
              context.getWorld().getTime() - respawnedAt,
              "the respawned player still runs its actions each tick");
          context.assertFalse(
              ReceivedPackets.ofType(respawned, HealthUpdateS2CPacket.class).isEmpty(),
              "the respawned player still ticks and its packets can be read");
          context.complete();
        });
  }

  @AfterBatch(batchId = RESPAWNS)
  public void theRespawnedPlayerIsGoneAfterItsTest(ServerWorld world) {
    if (world.getServer().getPlayerManager().getPlayer(respawnedPlayer) != null) {
      throw new IllegalStateException(
          "A respawned test player was still on the server after its test passed");
    }
  }

  private static boolean hurt(TestContext context, ServerPlayerEntity player) {
    return player.damage(context.getWorld().getDamageSources().generic(), 1.0F);
  }

  private static String savedOperators(TestContext context) {
    Path file = players(context).getOpList().getFile().toPath();
    try {
      return Files.exists(file) ? Files.readString(file) : "";
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static PlayerManager players(TestContext context) {
    return context.getWorld().getServer().getPlayerManager();
  }
}
