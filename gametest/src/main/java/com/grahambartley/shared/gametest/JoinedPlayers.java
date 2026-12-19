package com.grahambartley.shared.gametest;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

final class JoinedPlayers {

  private static final Map<ServerPlayerEntity, JoinedPlayer> JOINED = new ConcurrentHashMap<>();

  private JoinedPlayers() {}

  static void add(ServerPlayerEntity player, JoinedPlayer joined) {
    JOINED.put(player, joined);
  }

  static Optional<JoinedPlayer> find(ServerPlayerEntity player) {
    return Optional.ofNullable(JOINED.get(player));
  }

  static JoinedPlayer of(ServerPlayerEntity player) {
    return find(player)
        .orElseThrow(
            () ->
                new IllegalArgumentException(
                    player.getGameProfile().getName() + " did not join through TestPlayers"));
  }

  static List<ServerPlayerEntity> on(MinecraftServer server) {
    return JOINED.keySet().stream().filter(player -> player.getServer() == server).toList();
  }

  static void forget(ServerPlayerEntity player) {
    JOINED.remove(player);
  }
}
