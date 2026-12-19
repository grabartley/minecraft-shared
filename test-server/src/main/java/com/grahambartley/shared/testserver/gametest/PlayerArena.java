package com.grahambartley.shared.testserver.gametest;

import net.minecraft.util.math.BlockPos;

final class PlayerArena {

  static final String TEMPLATE = "grahambartley_test_server:gun_arena";
  static final BlockPos STAND = new BlockPos(4, 1, 4);
  static final BlockPos BESIDE = STAND.east();
  static final BlockPos IN_THE_AIR = STAND.up(2);

  private PlayerArena() {}
}
