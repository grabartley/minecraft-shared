package com.grahambartley.shared.grapple.server;

import com.grahambartley.shared.grapple.api.GrapplePull;
import com.grahambartley.shared.grapple.pull.PullSession;
import net.minecraft.block.Block;
import net.minecraft.server.world.ServerWorld;

record ActivePull(ServerWorld world, Block held, PullSession session) {

  GrapplePull pull() {
    return session.pull();
  }

  boolean stillHolds() {
    return world.getBlockState(pull().block()).isOf(held);
  }

  ActivePull after(final PullSession next) {
    return new ActivePull(world, held, next);
  }
}
