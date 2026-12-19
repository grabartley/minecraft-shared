package com.grahambartley.shared.testserver.gametest;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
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

  private static volatile UUID leftAtTheEnd;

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
            TestPlayerSpec.at(new Vec3d(4.25, 1.0, 4.75))
                .named("Alex")
                .creative()
                .facing(Direction.EAST)
                .operator());

    context.assertEquals(player.getGameProfile().getName(), "Alex", "name");
    context.assertEquals(player.interactionManager.getGameMode(), GameMode.CREATIVE, "game mode");
    context.assertEquals(player.getYaw(), 270.0F, "the player faces east");
    context.assertEquals(
        player.getPos(), context.getAbsolute(new Vec3d(4.25, 1.0, 4.75)), "exact position");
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

    TestPlayers.setOperator(player, false);
    context.assertFalse(player.hasPermissionLevel(1), "no longer an operator");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayersGameTest.aNewPlayerCannotBeHurtUntilJoinProtectionEnds",
      tickLimit = TestPlayers.READY + 5)
  public void aNewPlayerCannotBeHurtUntilJoinProtectionEnds(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    context.assertFalse(hurt(context, player), "a player who just joined is protected");
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          context.assertTrue(
              hurt(context, player), "the protection is over once the player is ready");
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
      batchId = "TestPlayersGameTest.aJoinedPlayerTicksAndRunsItsActionsEachTick",
      tickLimit = 20)
  public void aJoinedPlayerTicksAndRunsItsActionsEachTick(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    AtomicInteger runs = new AtomicInteger();
    TestPlayers.beforeEachTick(player, runs::incrementAndGet);
    ReceivedPackets.forget(player);

    context.runAtTick(
        5,
        () -> {
          context.assertTrue(runs.get() >= 4, "the action ran each tick, ran " + runs.get());
          context.assertFalse(
              ReceivedPackets.ofType(player, HealthUpdateS2CPacket.class).isEmpty(),
              "the player ticked and told its client about its health");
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
        ReceivedPackets.chatKeys(staying).contains("multiplayer.player.left"),
        "the other player is told, as in a real disconnect");
    context.assertTrue(
        players(context).getPlayer(staying.getUuid()) == staying, "the other player stays");
    TestPlayers.finish(context, staying);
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

  private static boolean hurt(TestContext context, ServerPlayerEntity player) {
    return player.damage(context.getWorld().getDamageSources().generic(), 1.0F);
  }

  private static PlayerManager players(TestContext context) {
    return context.getWorld().getServer().getPlayerManager();
  }
}
