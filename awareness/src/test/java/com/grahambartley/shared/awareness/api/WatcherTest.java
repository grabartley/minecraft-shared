package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.UUID;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;

class WatcherTest {

  private static final RegistryKey<World> HOME =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("watcher_test", "home"));
  private static final RegistryKey<World> AWAY =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("watcher_test", "away"));

  @Test
  void aBlockWatcherKeepsItsOwnCopyOfThePosition() {
    final BlockPos.Mutable moving = new BlockPos.Mutable(1, 2, 3);
    final Watcher.BlockWatcher watcher = new Watcher.BlockWatcher(HOME, moving);
    moving.set(5, 5, 5);
    assertEquals(new BlockPos(1, 2, 3), watcher.at());
  }

  @Test
  void theSameBlockInAnotherDimensionIsAnotherWatcher() {
    assertNotEquals(
        new Watcher.BlockWatcher(HOME, BlockPos.ORIGIN),
        new Watcher.BlockWatcher(AWAY, BlockPos.ORIGIN));
  }

  @Test
  void entityWatchersMatchByUuid() {
    final UUID id = UUID.randomUUID();
    assertEquals(new Watcher.EntityWatcher(id), new Watcher.EntityWatcher(id));
  }
}
