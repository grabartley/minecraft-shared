package com.grahambartley.shared.awareness.network;

import com.grahambartley.shared.awareness.api.Watcher;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;

public final class WatcherResolver {

  public static final double RANGE = 48.0;

  private WatcherResolver() {}

  public static Optional<PlacedWatcher> inRange(
      final Watcher watcher, final ServerPlayerEntity player) {
    final ServerWorld world = player.getServerWorld();
    return switch (watcher) {
      case Watcher.EntityWatcher entity -> {
        final Entity found = world.getEntity(entity.uuid());
        yield found != null && found.isAlive() && near(player, found.getPos())
            ? Optional.of(
                new PlacedWatcher(
                    new WatcherRef.EntityRef(found.getId()), BlockPos.ofFloored(found.getEyePos())))
            : Optional.empty();
      }
      case Watcher.BlockWatcher block ->
          block.dimension().equals(world.getRegistryKey())
                  && world.isChunkLoaded(
                      ChunkSectionPos.getSectionCoord(block.at().getX()),
                      ChunkSectionPos.getSectionCoord(block.at().getZ()))
                  && near(player, Vec3d.ofCenter(block.at()))
              ? Optional.of(new PlacedWatcher(new WatcherRef.BlockRef(block.at()), block.at()))
              : Optional.empty();
    };
  }

  private static boolean near(final ServerPlayerEntity player, final Vec3d at) {
    return player.getPos().squaredDistanceTo(at) <= RANGE * RANGE;
  }
}
