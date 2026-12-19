package com.grahambartley.shared.awareness.network;

import net.minecraft.util.math.BlockPos;

public record PlacedWatcher(WatcherRef ref, BlockPos eyes) {

  public PlacedWatcher {
    eyes = eyes.toImmutable();
  }
}
