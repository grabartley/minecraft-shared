package com.grahambartley.shared.testserver.gametest;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.network.packet.BrandCustomPayload;
import net.minecraft.network.packet.s2c.common.CustomPayloadS2CPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;

public final class ReceivedPacketsGameTest implements FabricGameTest {

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ReceivedPacketsGameTest.aJoinedPlayerReceivesTheJoinPackets")
  public void aJoinedPlayerReceivesTheJoinPackets(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);

    context.assertFalse(ReceivedPackets.all(player).isEmpty(), "the join sent packets");
    context.assertEquals(
        ReceivedPackets.ofType(player, GameJoinS2CPacket.class).size(), 1, "the game join packet");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ReceivedPacketsGameTest.chatAndActionBarAreReadApart")
  public void chatAndActionBarAreReadApart(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    ReceivedPackets.forget(player);

    player.sendMessage(
        Text.translatable("chat.test.outer", Text.translatable("chat.test.arg")), false);
    player.sendMessage(Text.translatable("bar.test"), true);

    context.assertEquals(
        ReceivedPackets.chat(player).stream().map(Text::getString).toList(),
        List.of("chat.test.outer"),
        "chat lines");
    context.assertEquals(
        ReceivedPackets.chatKeys(player), List.of("chat.test.outer", "chat.test.arg"), "chat keys");
    context.assertEquals(ReceivedPackets.actionBar(player).size(), 1, "action bar lines");
    context.assertEquals(ReceivedPackets.actionBarKeys(player), List.of("bar.test"), "bar keys");
    context.assertEquals(
        ReceivedPackets.messageKeys(player),
        List.of("chat.test.outer", "chat.test.arg", "bar.test"),
        "every message key in order");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ReceivedPacketsGameTest.packetsAreReadByTypeAndPayload")
  public void packetsAreReadByTypeAndPayload(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    ReceivedPackets.forget(player);

    player.networkHandler.sendPacket(new CustomPayloadS2CPacket(new BrandCustomPayload("test")));
    player.sendMessage(Text.literal("hello"), false);

    context.assertEquals(ReceivedPackets.all(player).size(), 2, "two packets");
    context.assertEquals(
        ReceivedPackets.ofType(player, GameMessageS2CPacket.class).size(), 1, "one message");
    context.assertEquals(
        ReceivedPackets.payloads(player, BrandCustomPayload.class).getFirst().brand(),
        "test",
        "the payload");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ReceivedPacketsGameTest.takeReadsAndForgetsWhileAllOnlyReads")
  public void takeReadsAndForgetsWhileAllOnlyReads(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    ReceivedPackets.forget(player);
    context.assertEquals(ReceivedPackets.all(player), List.of(), "forget empties the list");

    player.sendMessage(Text.literal("hello"), false);
    context.assertEquals(ReceivedPackets.all(player).size(), 1, "read once");
    context.assertEquals(ReceivedPackets.all(player).size(), 1, "reading again keeps it");
    context.assertEquals(ReceivedPackets.take(player).size(), 1, "take reads it");
    context.assertEquals(ReceivedPackets.all(player), List.of(), "take forgets it");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "ReceivedPacketsGameTest.aPlayerThatDidNotJoinThroughTestPlayersIsRefused")
  public void aPlayerThatDidNotJoinThroughTestPlayersIsRefused(TestContext context) {
    @SuppressWarnings("removal")
    ServerPlayerEntity mock = context.createMockCreativeServerPlayerInWorld();
    try {
      ReceivedPackets.all(mock);
      context.assertTrue(false, "reading a player who did not join here is refused");
    } catch (IllegalArgumentException expected) {
      context.assertTrue(
          expected.getMessage().contains("did not join through TestPlayers"), "says why");
    } finally {
      context.getWorld().getServer().getPlayerManager().remove(mock);
    }
    context.complete();
  }
}
