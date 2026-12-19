package com.grahambartley.shared.awareness.network;

import com.grahambartley.shared.awareness.ChannelTables;
import com.grahambartley.shared.awareness.api.AwarenessChannels;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public final class AwarenessSync {

  public static final int INTERVAL_TICKS = 2;

  private static final Map<UUID, Map<WatcherRef, WireEntry>> SENT = new HashMap<>();
  private static final Set<UUID> RESET = new HashSet<>();

  private AwarenessSync() {}

  public static boolean due(final long tick) {
    return tick % INTERVAL_TICKS == 0;
  }

  public static void tick(final MinecraftServer server) {
    if (!due(server.getTicks())) {
      return;
    }
    final Map<UUID, Map<WatcherRef, WireEntry>> now =
        SyncSnapshot.of(
            AwarenessChannels.all().stream()
                .map(
                    channel ->
                        new SyncSnapshot.Source(
                            channel.id(),
                            channel.indicatorsOn(server),
                            ChannelTables.of(channel.id())))
                .toList(),
            (watcher, playerId) ->
                Optional.ofNullable(server.getPlayerManager().getPlayer(playerId))
                    .flatMap(player -> WatcherResolver.inRange(watcher, player)),
            server.getTicks());
    for (final ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
      send(player, now.getOrDefault(player.getUuid(), Map.of()));
    }
  }

  public static void reset(final ServerPlayerEntity player) {
    if (SENT.containsKey(player.getUuid())) {
      RESET.add(player.getUuid());
    }
  }

  public static void forget(final UUID player) {
    SENT.remove(player);
    RESET.remove(player);
  }

  public static void clear() {
    SENT.clear();
    RESET.clear();
  }

  private static void send(final ServerPlayerEntity player, final Map<WatcherRef, WireEntry> now) {
    final UUID id = player.getUuid();
    final SyncPlan plan = SyncPlan.of(SENT.getOrDefault(id, Map.of()), now, RESET.remove(id));
    if (plan.empty()) {
      return;
    }
    if (!ServerPlayNetworking.canSend(player, AwarenessPayload.ID)) {
      SENT.remove(id);
      return;
    }
    for (final SyncPlan part : plan.split(AwarenessPayload.MAX_ENTRIES)) {
      ServerPlayNetworking.send(player, AwarenessPayload.of(part));
    }
    if (now.isEmpty()) {
      SENT.remove(id);
    } else {
      SENT.put(id, Map.copyOf(now));
    }
  }
}
