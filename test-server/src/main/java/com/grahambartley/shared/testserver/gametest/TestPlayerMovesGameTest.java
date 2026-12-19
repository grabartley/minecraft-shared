package com.grahambartley.shared.testserver.gametest;

import com.grahambartley.shared.gametest.TestPlayerMoves;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class TestPlayerMovesGameTest implements FabricGameTest {

  private static final int CLOCKWISE_90 = 1;

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayerMovesGameTest.moveToStandsThePlayerOnABlockAndKeepsItsFacing")
  public void moveToStandsThePlayerOnABlockAndKeepsItsFacing(TestContext context) {
    ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).facing(90.0F, 20.0F));
    player.setVelocity(1.0, 0.0, 0.0);

    TestPlayerMoves.moveTo(context, player, PlayerArena.BESIDE);

    context.assertEquals(
        player.getPos(),
        Vec3d.ofBottomCenter(context.getAbsolutePos(PlayerArena.BESIDE)),
        "the player stands on the middle of the block");
    context.assertEquals(player.getVelocity(), Vec3d.ZERO, "the player is still");
    context.assertTrue(player.isOnGround(), "the player stands on the floor");
    context.assertEquals(player.getYaw(), 90.0F, "the yaw is kept");
    context.assertEquals(player.getPitch(), 20.0F, "the pitch is kept");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayerMovesGameTest.aPlayerMovedIntoTheAirIsNotOnTheGround")
  public void aPlayerMovedIntoTheAirIsNotOnTheGround(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);

    TestPlayerMoves.moveTo(
        context, player, Vec3d.ofBottomCenter(PlayerArena.IN_THE_AIR), 45.0F, -10.0F);

    context.assertFalse(player.isOnGround(), "the player is in the air");
    context.assertEquals(player.getYaw(), 45.0F, "yaw");
    context.assertEquals(player.getPitch(), -10.0F, "pitch");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayerMovesGameTest.faceTurnsThePlayerHeadAndBody")
  public void faceTurnsThePlayerHeadAndBody(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);

    TestPlayerMoves.face(context, player, Direction.WEST);
    context.assertEquals(player.getYaw(), 90.0F, "the player faces west");
    context.assertEquals(player.getHeadYaw(), 90.0F, "the head turns too");
    context.assertEquals(player.getBodyYaw(), 90.0F, "the body turns too");
    context.assertEquals(player.getPitch(), 0.0F, "a level pitch");

    TestPlayerMoves.face(context, player, 10.0F, 30.0F);
    context.assertEquals(player.getYaw(), 10.0F, "yaw");
    context.assertEquals(player.getPitch(), 30.0F, "pitch");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayerMovesGameTest.facingTurnsWithARotatedTestStructure",
      rotation = CLOCKWISE_90)
  public void facingTurnsWithARotatedTestStructure(TestContext context) {
    ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).facing(Direction.EAST));

    Direction expected = context.getRotation().rotate(Direction.EAST);
    context.assertEquals(
        Direction.fromRotation(player.getYaw()),
        expected,
        "the player faces east in the structure");
    context.assertEquals(
        player.getPos(),
        Vec3d.ofBottomCenter(context.getAbsolutePos(PlayerArena.STAND)),
        "the position turns with the structure");
    TestPlayers.finish(context, player);
  }
}
