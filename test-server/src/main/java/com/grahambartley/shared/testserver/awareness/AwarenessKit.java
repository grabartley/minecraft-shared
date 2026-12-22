package com.grahambartley.shared.testserver.awareness;

import com.grahambartley.shared.awareness.network.AwarenessPayload;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.List;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

final class AwarenessKit {

  static final String ARENA = "gb_test_server:gun_arena";
  static final BlockPos PLAYER = new BlockPos(1, 2, 1);
  static final BlockPos GUARD = new BlockPos(7, 2, 7);

  private AwarenessKit() {}

  static HuskEntity guard(final TestContext context, final BlockPos at) {
    final HuskEntity husk = context.spawnEntity(EntityType.HUSK, at);
    husk.setAiDisabled(true);
    husk.setPersistent();
    return husk;
  }

  static ServerPlayerEntity listener(final TestContext context) {
    return listener(context, PLAYER);
  }

  static ServerPlayerEntity listener(final TestContext context, final BlockPos at) {
    return TestPlayers.join(context, TestPlayerSpec.at(at).declaring(AwarenessPayload.ID.id()));
  }

  static List<AwarenessPayload> received(final ServerPlayerEntity player) {
    final List<AwarenessPayload> payloads =
        ReceivedPackets.payloads(player, AwarenessPayload.class);
    ReceivedPackets.forget(player);
    return payloads;
  }
}
