package com.grahambartley.shared.testserver.gametest;

import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerItems;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeverBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.message.ChatVisibility;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

public final class ClientActionsGameTest implements FabricGameTest {

  private static final Identifier CHANNEL = Identifier.of("gb_test_server", "probe");
  private static final BlockPos LEVER = PlayerArena.STAND.north(2);
  private static final float TURNED = 90.0F;
  private static final int CLOCKWISE_90 = 1;

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.declaredChannelsLetTheServerSend")
  public void declaredChannelsLetTheServerSend(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    context.assertFalse(ServerPlayNetworking.canSend(player, CHANNEL), "not declared yet");

    ClientActions.declareChannels(player, CHANNEL);

    context.assertTrue(ServerPlayNetworking.canSend(player, CHANNEL), "declared after joining");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.channelsInTheSpecAreDeclaredWhileJoining")
  public void channelsInTheSpecAreDeclaredWhileJoining(TestContext context) {
    ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).declaring(CHANNEL));

    context.assertTrue(ServerPlayNetworking.canSend(player, CHANNEL), "declared while joining");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.useOnFlipsALeverAsAClickWould")
  public void useOnFlipsALeverAsAClickWould(TestContext context) {
    context.setBlockState(LEVER, Blocks.LEVER.getDefaultState());
    ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).facing(Direction.NORTH));

    ClientActions.useOn(context, player, LEVER, Direction.UP);

    context.assertTrue(context.getBlockState(LEVER).get(LeverBlock.POWERED), "the lever is on");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.useOnTurnsTheSideWithARotatedTestStructure",
      rotation = CLOCKWISE_90)
  public void useOnTurnsTheSideWithARotatedTestStructure(TestContext context) {
    context.setBlockState(LEVER, Blocks.STONE);
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    TestPlayerItems.hold(player, new ItemStack(Items.STONE));

    ClientActions.useOn(context, player, LEVER, Direction.EAST);

    context.expectBlock(Blocks.STONE, LEVER.east());
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.commandRunsWithThePlayersPermission")
  public void commandRunsWithThePlayersPermission(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    ServerPlayerEntity operator =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.BESIDE).operator());

    ClientActions.command(player, "gamemode creative");
    ClientActions.command(operator, "/gamemode creative");

    context.assertEquals(
        player.interactionManager.getGameMode(), GameMode.SURVIVAL, "a player may not use it");
    context.assertEquals(
        operator.interactionManager.getGameMode(), GameMode.CREATIVE, "an operator may");
    TestPlayers.finish(context, player, operator);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.setChatVisibilityChangesTheClientOption")
  public void setChatVisibilityChangesTheClientOption(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);

    ClientActions.setChatVisibility(player, ChatVisibility.HIDDEN);

    context.assertEquals(player.getClientChatVisibility(), ChatVisibility.HIDDEN, "chat hidden");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.aConfirmedTeleportLetsTheClientTurnAgain")
  public void aConfirmedTeleportLetsTheClientTurnAgain(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    Vec3d target = Vec3d.ofBottomCenter(context.getAbsolutePos(PlayerArena.BESIDE));
    player.networkHandler.requestTeleport(target.x, target.y, target.z, 0.0F, 0.0F);

    ClientActions.confirmTeleports(player);
    ClientActions.confirmTeleports(player);
    player.networkHandler.onPlayerMove(new PlayerMoveC2SPacket.LookAndOnGround(TURNED, 0.0F, true));

    context.assertTrue(
        context.getWorld().getServer().getPlayerManager().getPlayer(player.getUuid()) == player,
        "confirming twice does not disconnect the player");
    context.assertEquals(player.getYaw(), TURNED, "the server takes the client turning again");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.useOnOpensAChestScreenAsInARealGame")
  public void useOnOpensAChestScreenAsInARealGame(TestContext context) {
    context.setBlockState(LEVER, Blocks.CHEST);
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    ReceivedPackets.forget(player);

    ClientActions.useOn(context, player, LEVER, Direction.SOUTH);

    context.assertTrue(
        player.currentScreenHandler instanceof GenericContainerScreenHandler,
        "the chest screen is open on the server");
    context.assertEquals(
        ReceivedPackets.ofType(player, OpenScreenS2CPacket.class).size(),
        1,
        "the client is told to open the screen");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.respawnRefusesALivingPlayer")
  public void respawnRefusesALivingPlayer(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);

    try {
      ClientActions.respawn(player);
      context.assertTrue(false, "respawning a living player is refused");
    } catch (IllegalArgumentException expected) {
      context.assertEquals(
          expected.getMessage(),
          player.getGameProfile().getName() + " is alive, and the game only respawns dead players",
          "the refusal says why");
    }
    context.assertTrue(
        context.getWorld().getServer().getPlayerManager().getPlayer(player.getUuid()) == player,
        "the living player was not respawned");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.aTeleportIsConfirmedAfterItsPacketWasForgotten")
  public void aTeleportIsConfirmedAfterItsPacketWasForgotten(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    Vec3d target = Vec3d.ofBottomCenter(context.getAbsolutePos(PlayerArena.BESIDE));
    player.networkHandler.requestTeleport(target.x, target.y, target.z, 0.0F, 0.0F);
    ReceivedPackets.forget(player);

    ClientActions.confirmTeleports(player);
    player.networkHandler.onPlayerMove(new PlayerMoveC2SPacket.LookAndOnGround(TURNED, 0.0F, true));

    context.assertEquals(player.getYaw(), TURNED, "the server takes the client turning again");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ClientActionsGameTest.aPlayerWhoWatchesTheirSurroundingsIsShownTheOthersNearby",
      tickLimit = TestPlayers.READY + 5)
  public void aPlayerWhoWatchesTheirSurroundingsIsShownTheOthersNearby(TestContext context) {
    ServerPlayerEntity watcher = TestPlayers.join(context, PlayerArena.STAND);
    ServerPlayerEntity other = TestPlayers.join(context, PlayerArena.BESIDE);
    TestPlayers.beforeEachTick(watcher, () -> ClientActions.watchSurroundings(watcher));

    context.runAtTick(
        TestPlayers.READY,
        () -> {
          context.assertTrue(
              PlayerLookup.tracking(other).contains(watcher), "the watcher is shown the other");
          TestPlayers.finish(context, watcher, other);
        });
  }
}
