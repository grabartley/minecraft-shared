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
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.packet.c2s.common.CustomPayloadC2SPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.OperatorEntry;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

public final class TestPlayers {

  public static final int JOIN_PROTECTION_TICKS = 60;
  public static final int READY = JOIN_PROTECTION_TICKS + 2;
  public static final int OPERATOR_LEVEL = 4;

  static final String NAME_PREFIX = "shared-";

  private static final AtomicInteger NAMES = new AtomicInteger();

  private static final Map<ServerPlayerEntity, List<Runnable>> ACTIONS =
      Collections.synchronizedMap(new WeakHashMap<>());

  private static final Map<ServerPlayerEntity, EmbeddedChannel> CHANNELS =
      Collections.synchronizedMap(new WeakHashMap<>());

  private TestPlayers() {}

  public static ServerPlayerEntity join(final TestContext context, final BlockPos relative) {
    return join(context, relative, UUID.randomUUID());
  }

  public static ServerPlayerEntity join(
      final TestContext context, final BlockPos relative, final UUID id) {
    final MinecraftServer server = context.getWorld().getServer();
    final ConnectedClientData data =
        ConnectedClientData.createDefault(
            new GameProfile(id, NAME_PREFIX + NAMES.incrementAndGet()), false);
    final ServerPlayerEntity player =
        new ServerPlayerEntity(
            server, context.getWorld(), data.gameProfile(), data.syncedOptions());
    final ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
    final EmbeddedChannel channel = new EmbeddedChannel(connection);
    server.getPlayerManager().onPlayerConnect(connection, player, data);
    CHANNELS.put(player, channel);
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

  public static void declareChannels(
      final ServerPlayerEntity player, final Identifier... channels) {
    player.networkHandler.onCustomPayload(
        new CustomPayloadC2SPacket(
            new RegistrationPayload(RegistrationPayload.REGISTER, List.of(channels))));
  }

  public static void makeOperator(final ServerPlayerEntity player) {
    final MinecraftServer server = player.getServer();
    server
        .getPlayerManager()
        .getOpList()
        .add(new OperatorEntry(player.getGameProfile(), OPERATOR_LEVEL, false));
    server.getPlayerManager().sendCommandTree(player);
  }

  public static void beforeEachTick(final ServerPlayerEntity player, final Runnable action) {
    ACTIONS.computeIfAbsent(player, unused -> new ArrayList<>()).add(action);
  }

  public static List<Object> sent(final ServerPlayerEntity player) {
    final EmbeddedChannel channel = CHANNELS.get(player);
    final List<Object> sent = new ArrayList<>();
    for (Object packet = channel.readOutbound(); packet != null; packet = channel.readOutbound()) {
      sent.add(packet);
    }
    return sent;
  }

  public static void finish(final TestContext context, final ServerPlayerEntity... players) {
    for (final ServerPlayerEntity player : players) {
      CHANNELS.remove(player);
      context.getWorld().getServer().getPlayerManager().getOpList().remove(player.getGameProfile());
      context.getWorld().getServer().getPlayerManager().remove(player);
    }
    context.complete();
  }
}
