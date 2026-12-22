package com.grahambartley.shared.chunks;

import com.grahambartley.shared.chunks.mixin.ServerEntityManagerAccessor;
import com.grahambartley.shared.chunks.mixin.ServerWorldAccessor;
import java.util.function.Supplier;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerEntityManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.entity.EntityTrackingStatus;

public final class ChunkEntities {

  private ChunkEntities() {}

  public static boolean shown(final ServerWorld world, final ChunkPos chunk) {
    return world.isChunkLoaded(chunk.toLong()) && status(world, chunk).shouldTrack();
  }

  public static <T> T whileHidden(
      final ServerWorld world, final ChunkPos chunk, final Supplier<T> action) {
    if (!world.getServer().isOnThread()) {
      throw new IllegalStateException("A chunk's entities can only be hidden on the server thread");
    }
    if (!shown(world, chunk)) {
      throw new IllegalStateException("Only a chunk whose entities are shown can be hidden");
    }
    final EntityTrackingStatus before = status(world, chunk);
    final ServerEntityManager<Entity> manager = manager(world);
    manager.updateTrackingStatus(chunk, EntityTrackingStatus.HIDDEN);
    try {
      return action.get();
    } finally {
      manager.updateTrackingStatus(chunk, before);
    }
  }

  private static EntityTrackingStatus status(final ServerWorld world, final ChunkPos chunk) {
    return ((ServerEntityManagerAccessor) manager(world))
        .gbChunks$trackingStatuses()
        .get(chunk.toLong());
  }

  private static ServerEntityManager<Entity> manager(final ServerWorld world) {
    return ((ServerWorldAccessor) world).gbChunks$entityManager();
  }
}
