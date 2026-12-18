package com.grahambartley.shared.testserver;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

public final class TestPlayers {

  public static final int JOIN_PROTECTION_TICKS = 60;
  public static final int READY = JOIN_PROTECTION_TICKS + 2;

  static final String NAME_PREFIX = "shared-";

  private static final AtomicInteger NAMES = new AtomicInteger();

  private static final Map<ServerPlayerEntity, List<Runnable>> ACTIONS =
      Collections.synchronizedMap(new WeakHashMap<>());

  private TestPlayers() {}

  public static ServerPlayerEntity join(final TestContext context, final BlockPos relative) {
    final MinecraftServer server = context.getWorld().getServer();
    final ConnectedClientData data =
        ConnectedClientData.createDefault(
            new GameProfile(UUID.randomUUID(), NAME_PREFIX + NAMES.incrementAndGet()), false);
    final ServerPlayerEntity player =
        new ServerPlayerEntity(
            server, context.getWorld(), data.gameProfile(), data.syncedOptions());
    final ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
    new EmbeddedChannel(connection);
    server.getPlayerManager().onPlayerConnect(connection, player, data);
    player.changeGameMode(GameMode.SURVIVAL);
    final Vec3d at = context.getAbsolute(Vec3d.ofBottomCenter(relative));
    player.refreshPositionAndAngles(at.x, at.y, at.z, 0.0F, 0.0F);
    context.runAtEveryTick(
        () -> {
          if (!player.isRemoved()) {
            List.copyOf(ACTIONS.getOrDefault(player, List.of())).forEach(Runnable::run);
            player.playerTick();
          }
        });
    return player;
  }

  public static void beforeEachTick(final ServerPlayerEntity player, final Runnable action) {
    ACTIONS.computeIfAbsent(player, unused -> new ArrayList<>()).add(action);
  }

  public static void finish(final TestContext context, final ServerPlayerEntity... players) {
    for (final ServerPlayerEntity player : players) {
      context.getWorld().getServer().getPlayerManager().remove(player);
    }
    context.complete();
  }
}
