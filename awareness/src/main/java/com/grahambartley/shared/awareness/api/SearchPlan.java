package com.grahambartley.shared.awareness.api;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public interface SearchPlan {

  BlockPos home();

  boolean follows(ServerPlayerEntity player);

  default double speed() {
    return 1.0;
  }
}
