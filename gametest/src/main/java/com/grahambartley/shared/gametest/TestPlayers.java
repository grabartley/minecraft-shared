package com.grahambartley.shared.gametest;

import com.grahambartley.shared.gametest.mixin.GameTestStateAccessor;
import com.grahambartley.shared.gametest.mixin.ServerConfigListAccessor;
import com.grahambartley.shared.gametest.mixin.ServerPlayerEntityAccessor;
import com.grahambartley.shared.gametest.mixin.TestContextAccessor;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.network.ClientConnection;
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

  public static final int READY = 60;
  public static final int OPERATOR_LEVEL = 4;

  private static final String NAME_PREFIX = "gb-test-";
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
    if (server.getPlayerManager().getPlayer(profile.getId()) != null) {
      throw new IllegalArgumentException(
          "A player with the id " + profile.getId() + " is already on the server");
    }
    ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
    JoinedPlayer joined =
        new JoinedPlayer(
            profile,
            server,
            new EmbeddedChannel(connection),
            spec.channels(),
            spec.runsPlayerTick() && !spec.movesLikeItsClient());
    if (spec.movesLikeItsClient()) {
      ClientMovement movement = new ClientMovement();
      joined.channel().pipeline().addLast(movement);
      joined.beforeEachTick(() -> joined.current().ifPresent(movement::tick));
    }
    JoinedPlayers.add(joined);
    LeaveWhenTestEnds.attachFirst(
        ((GameTestStateAccessor) ((TestContextAccessor) context).getRunningGametest())
            .getTestListeners(),
        () -> {
          leave(server.getPlayerManager(), profile);
          JoinedPlayers.forget(profile.getId());
        });
    if (spec.isOperator()) {
      op(server.getPlayerManager(), profile, OPERATOR_LEVEL);
    }
    ConnectedClientData data = ConnectedClientData.createDefault(profile, false);
    ServerPlayerEntity player =
        new ServerPlayerEntity(server, context.getWorld(), profile, data.syncedOptions());
    server.getPlayerManager().onPlayerConnect(connection, player, data);
    ClientActions.confirmTeleports(player);
    player.changeGameMode(spec.gameMode());
    if (!spec.hasJoinProtection()) {
      ((ServerPlayerEntityAccessor) player).setJoinProtectionTicks(0);
    }
    TestPlayerMoves.moveTo(context, player, spec.position(), spec.yaw(), spec.pitch());
    return player;
  }

  public static void beforeEachTick(ServerPlayerEntity player, Runnable action) {
    JoinedPlayers.of(player.getGameProfile()).beforeEachTick(action);
  }

  public static void setOperator(ServerPlayerEntity player, boolean operator) {
    if (operator) {
      setOperatorLevel(player, OPERATOR_LEVEL);
      return;
    }
    PlayerManager players = player.getServer().getPlayerManager();
    deop(players, player.getGameProfile());
    players.sendCommandTree(player);
  }

  public static void setOperatorLevel(ServerPlayerEntity player, int level) {
    if (level < 1 || level > OPERATOR_LEVEL) {
      throw new IllegalArgumentException(
          "An operator level is from 1 to " + OPERATOR_LEVEL + ", not " + level);
    }
    PlayerManager players = player.getServer().getPlayerManager();
    op(players, player.getGameProfile(), level);
    players.sendCommandTree(player);
  }

  public static void leave(ServerPlayerEntity... players) {
    for (ServerPlayerEntity player : players) {
      leave(player.getServer().getPlayerManager(), player.getGameProfile());
    }
  }

  public static void leaveAll(MinecraftServer server) {
    for (JoinedPlayer joined : JoinedPlayers.on(server)) {
      leave(server.getPlayerManager(), joined.profile());
    }
  }

  public static void finish(TestContext context, ServerPlayerEntity... players) {
    leave(players);
    context.complete();
  }

  private static void leave(PlayerManager players, GameProfile profile) {
    if (players.isOperator(profile)) {
      deop(players, profile);
    }
    if (players.getPlayer(profile.getId()) != null) {
      ClientConnection connection = JoinedPlayers.of(profile).connection();
      connection.disconnect(LEFT_REASON);
      connection.handleDisconnection();
    }
  }

  private static String nextName() {
    joinedCount++;
    return NAME_PREFIX + joinedCount;
  }

  private static void op(PlayerManager players, GameProfile profile, int level) {
    ServerConfigListAccessor ops = (ServerConfigListAccessor) players.getOpList();
    ops.getEntriesByKey().put(ops.keyOf(profile), new OperatorEntry(profile, level, false));
  }

  private static void deop(PlayerManager players, GameProfile profile) {
    ServerConfigListAccessor ops = (ServerConfigListAccessor) players.getOpList();
    ops.getEntriesByKey().remove(ops.keyOf(profile));
  }
}
