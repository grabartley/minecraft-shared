package com.grahambartley.shared.gametest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

final class JoinedPlayers {

  private static final Map<ServerPlayerEntity, JoinedPlayer> JOINED = new LinkedHashMap<>();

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

  static void tick(MinecraftServer server) {
    for (ServerPlayerEntity player : on(server)) {
      JoinedPlayer joined = JOINED.get(player);
      if (joined != null && !player.isRemoved()) {
        joined.runBeforeTick();
        if (joined.runsPlayerTick()) {
          player.playerTick();
        }
      }
    }
  }

  static void forget(ServerPlayerEntity player) {
    JOINED.remove(player);
  }
}
