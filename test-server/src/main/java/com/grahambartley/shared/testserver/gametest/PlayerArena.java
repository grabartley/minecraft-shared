package com.grahambartley.shared.testserver.gametest;

import net.minecraft.util.math.BlockPos;

public final class PlayerArena {

  public static final String TEMPLATE = "gb_test_server:gun_arena";
  public static final BlockPos STAND = new BlockPos(4, 2, 4);
  public static final BlockPos BESIDE = STAND.east();
  public static final BlockPos IN_THE_AIR = STAND.up(2);

  private PlayerArena() {}
}
