package com.grahambartley.shared.gametest;

import com.grahambartley.shared.gametest.mixin.ServerPlayerEntityAccessor;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.DisconnectionInfo;
import net.minecraft.network.NetworkSide;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.OperatorEntry;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class TestPlayers {

  public static final int JOIN_PROTECTION_TICKS = 60;
  public static final int READY = JOIN_PROTECTION_TICKS + 2;
  public static final int OPERATOR_LEVEL = 4;

  static final String NAME_PREFIX = "gb-test-";

  private static final Text LEFT_REASON = Text.literal("The gametest ended");
  private static final AtomicInteger NAMES = new AtomicInteger();

  private TestPlayers() {}

  public static ServerPlayerEntity join(TestContext context, BlockPos relative) {
    return join(context, TestPlayerSpec.at(relative));
  }

  public static ServerPlayerEntity join(TestContext context, Vec3d relative) {
    return join(context, TestPlayerSpec.at(relative));
  }

  public static ServerPlayerEntity join(TestContext context, TestPlayerSpec spec) {
    MinecraftServer server = context.getWorld().getServer();
    GameProfile profile =
        new GameProfile(
            spec.id().orElseGet(UUID::randomUUID),
            spec.name().orElseGet(() -> NAME_PREFIX + NAMES.incrementAndGet()));
    ConnectedClientData data = ConnectedClientData.createDefault(profile, false);
    ServerPlayerEntity player =
        new ServerPlayerEntity(server, context.getWorld(), profile, data.syncedOptions());
    ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
    JoinedPlayer joined = new JoinedPlayer(new EmbeddedChannel(connection), spec.channels());
    JoinedPlayers.add(player, joined);
    if (spec.isOperator()) {
      server.getPlayerManager().getOpList().add(new OperatorEntry(profile, OPERATOR_LEVEL, false));
    }
    server.getPlayerManager().onPlayerConnect(connection, player, data);
    ClientActions.confirmTeleports(player);
    player.changeGameMode(spec.gameMode());
    if (!spec.hasJoinProtection()) {
      ((ServerPlayerEntityAccessor) player).setJoinProtectionTicks(0);
    }
    TestPlayerMoves.moveTo(context, player, spec.position(), spec.yaw(), spec.pitch());
    LeaveWhenTestEnds.attach(context, player);
    context.runAtEveryTick(
        () -> {
          if (!player.isRemoved()) {
            joined.runBeforeTick();
            player.playerTick();
          }
        });
    return player;
  }

  public static void beforeEachTick(ServerPlayerEntity player, Runnable action) {
    JoinedPlayers.of(player).beforeEachTick(action);
  }

  public static void setOperator(ServerPlayerEntity player, boolean operator) {
    PlayerManager players = player.getServer().getPlayerManager();
    if (operator) {
      players.getOpList().add(new OperatorEntry(player.getGameProfile(), OPERATOR_LEVEL, false));
    } else {
      players.getOpList().remove(player.getGameProfile());
    }
    players.sendCommandTree(player);
  }

  public static void leave(ServerPlayerEntity... players) {
    for (ServerPlayerEntity player : players) {
      PlayerManager manager = player.getServer().getPlayerManager();
      if (manager.isOperator(player.getGameProfile())) {
        manager.getOpList().remove(player.getGameProfile());
      }
      if (manager.getPlayer(player.getUuid()) == player) {
        player.networkHandler.onDisconnected(new DisconnectionInfo(LEFT_REASON));
      }
    }
  }

  public static void leaveAll(MinecraftServer server) {
    JoinedPlayers.on(server).forEach(TestPlayers::leave);
  }

  public static void finish(TestContext context, ServerPlayerEntity... players) {
    leave(players);
    context.complete();
  }
}
