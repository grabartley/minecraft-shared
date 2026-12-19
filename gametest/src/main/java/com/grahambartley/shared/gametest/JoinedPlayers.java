package com.grahambartley.shared.gametest;

import com.mojang.authlib.GameProfile;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

final class JoinedPlayers {

  private static final Map<UUID, JoinedPlayer> JOINED = new LinkedHashMap<>();

  private JoinedPlayers() {}

  static void add(JoinedPlayer joined) {
    JOINED.put(joined.profile().getId(), joined);
  }

  static Optional<JoinedPlayer> find(UUID id) {
    return Optional.ofNullable(JOINED.get(id));
  }

  static JoinedPlayer of(GameProfile profile) {
    return find(profile.getId())
        .orElseThrow(
            () ->
                new IllegalArgumentException(
                    profile.getName() + " did not join through TestPlayers"));
  }

  static List<JoinedPlayer> on(MinecraftServer server) {
    return JOINED.values().stream().filter(joined -> joined.server() == server).toList();
  }

  static void tick(MinecraftServer server) {
    for (JoinedPlayer joined : on(server)) {
      joined.current().ifPresent(player -> joined.tick(player::playerTick));
    }
  }

  static void forget(UUID id) {
    JOINED.remove(id);
  }
}
