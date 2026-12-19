package com.grahambartley.shared.gametest;

import com.grahambartley.shared.gametest.mixin.ServerPlayerEntityAccessor;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.DisconnectionInfo;
import net.minecraft.network.NetworkSide;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class TestPlayers {

  public static final int JOIN_PROTECTION_TICKS = 60;
  public static final int READY = JOIN_PROTECTION_TICKS;
  public static final int OPERATOR_LEVEL = 4;

  static final String NAME_PREFIX = "gb-test-";

  private static final Text LEFT_REASON = Text.literal("The gametest ended");
  private static int joinedCount;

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
            spec.id().orElseGet(UUID::randomUUID), spec.name().orElseGet(TestPlayers::nextName));
    if (server.isHost(profile)) {
      throw new IllegalArgumentException(
          profile.getName() + " is the host's name, and the server stops when the host leaves");
    }
    ConnectedClientData data = ConnectedClientData.createDefault(profile, false);
    ServerPlayerEntity player =
        new ServerPlayerEntity(server, context.getWorld(), profile, data.syncedOptions());
    ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
    JoinedPlayer joined =
        new JoinedPlayer(new EmbeddedChannel(connection), spec.channels(), spec.runsPlayerTick());
    JoinedPlayers.add(player, joined);
    if (spec.isOperator()) {
      TestOperators.add(server.getPlayerManager(), profile);
    }
    server.getPlayerManager().onPlayerConnect(connection, player, data);
    ClientActions.confirmTeleports(player);
    player.changeGameMode(spec.gameMode());
    if (!spec.hasJoinProtection()) {
      ((ServerPlayerEntityAccessor) player).setJoinProtectionTicks(0);
    }
    TestPlayerMoves.moveTo(context, player, spec.position(), spec.yaw(), spec.pitch());
    LeaveWhenTestEnds.attach(context, player);
    return player;
  }

  private static String nextName() {
    joinedCount++;
    return NAME_PREFIX + joinedCount;
  }

  public static void beforeEachTick(ServerPlayerEntity player, Runnable action) {
    JoinedPlayers.of(player).beforeEachTick(action);
  }

  public static void setOperator(ServerPlayerEntity player, boolean operator) {
    PlayerManager players = player.getServer().getPlayerManager();
    if (operator) {
      TestOperators.add(players, player.getGameProfile());
    } else {
      TestOperators.remove(players, player.getGameProfile());
    }
    players.sendCommandTree(player);
  }

  public static void leave(ServerPlayerEntity... players) {
    for (ServerPlayerEntity player : players) {
      PlayerManager manager = player.getServer().getPlayerManager();
      if (manager.isOperator(player.getGameProfile())) {
        TestOperators.remove(manager, player.getGameProfile());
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
