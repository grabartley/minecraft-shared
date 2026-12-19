package com.grahambartley.shared.gametest;

import com.grahambartley.shared.gametest.mixin.ServerConfigListAccessor;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.OperatorEntry;
import net.minecraft.server.PlayerManager;

final class TestOperators {

  private TestOperators() {}

  static void add(PlayerManager players, GameProfile profile) {
    ServerConfigListAccessor ops = (ServerConfigListAccessor) players.getOpList();
    ops.getEntriesByKey()
        .put(ops.keyOf(profile), new OperatorEntry(profile, TestPlayers.OPERATOR_LEVEL, false));
  }

  static void remove(PlayerManager players, GameProfile profile) {
    ServerConfigListAccessor ops = (ServerConfigListAccessor) players.getOpList();
    ops.getEntriesByKey().remove(ops.keyOf(profile));
  }
}
