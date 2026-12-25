package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;

class WatcherTest {

  private static final RegistryKey<World> HOME =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("watcher_test", "home"));

  @Test
  void aBlockWatcherKeepsItsOwnCopyOfThePosition() {
    final BlockPos.Mutable moving = new BlockPos.Mutable(1, 2, 3);
    final Watcher.BlockWatcher watcher = new Watcher.BlockWatcher(HOME, moving);
    moving.set(5, 5, 5);
    assertEquals(new BlockPos(1, 2, 3), watcher.at());
  }
}
