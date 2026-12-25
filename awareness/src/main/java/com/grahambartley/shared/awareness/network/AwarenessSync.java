package com.grahambartley.shared.awareness.network;

import com.grahambartley.shared.awareness.AwarenessChannels;
import com.grahambartley.shared.awareness.api.Watcher;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;

public final class AwarenessSync {

  public static final int INTERVAL_TICKS = 2;
  private static final double RANGE = 48.0;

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
                            AwarenessChannels.table(channel.id())))
                .toList(),
            (watcher, playerId) ->
                Optional.ofNullable(server.getPlayerManager().getPlayer(playerId))
                    .flatMap(player -> inRange(watcher, player)),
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

  private static Optional<SyncSnapshot.Placed> inRange(
      final Watcher watcher, final ServerPlayerEntity player) {
    final ServerWorld world = player.getServerWorld();
    return switch (watcher) {
      case Watcher.EntityWatcher entity -> {
        final Entity found = world.getEntity(entity.uuid());
        yield found != null && found.isAlive() && near(player, found.getPos())
            ? Optional.of(
                new SyncSnapshot.Placed(
                    new WatcherRef.EntityRef(found.getId()), BlockPos.ofFloored(found.getEyePos())))
            : Optional.empty();
      }
      case Watcher.BlockWatcher block ->
          block.dimension().equals(world.getRegistryKey())
                  && world.isChunkLoaded(
                      ChunkSectionPos.getSectionCoord(block.at().getX()),
                      ChunkSectionPos.getSectionCoord(block.at().getZ()))
                  && near(player, Vec3d.ofCenter(block.at()))
              ? Optional.of(
                  new SyncSnapshot.Placed(new WatcherRef.BlockRef(block.at()), block.at()))
              : Optional.empty();
    };
  }

  private static boolean near(final ServerPlayerEntity player, final Vec3d at) {
    return player.getPos().squaredDistanceTo(at) <= RANGE * RANGE;
  }
}
