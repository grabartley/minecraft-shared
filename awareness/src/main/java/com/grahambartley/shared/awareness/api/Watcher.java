package com.grahambartley.shared.awareness.api;

import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public sealed interface Watcher permits Watcher.EntityWatcher, Watcher.BlockWatcher {

  static Watcher of(final Entity entity) {
    return new EntityWatcher(entity.getUuid());
  }

  static Watcher of(final World world, final BlockPos pos) {
    return new BlockWatcher(world.getRegistryKey(), pos);
  }

  record EntityWatcher(UUID uuid) implements Watcher {}

  record BlockWatcher(RegistryKey<World> dimension, BlockPos at) implements Watcher {

    public BlockWatcher {
      at = at.toImmutable();
    }
  }
}
