package com.grahambartley.shared.testserver.awareness;

import com.grahambartley.shared.awareness.network.AwarenessPayload;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.List;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

final class AwarenessKit {

  static final String ARENA = "gb_test_server:gun_arena";
  static final BlockPos PLAYER = new BlockPos(1, 1, 1);
  static final BlockPos GUARD = new BlockPos(7, 1, 7);

  private AwarenessKit() {}

  static ZombieEntity guard(final TestContext context, final BlockPos at) {
    final ZombieEntity zombie = context.spawnEntity(EntityType.ZOMBIE, at);
    zombie.setAiDisabled(true);
    zombie.setPersistent();
    return zombie;
  }

  static ServerPlayerEntity listener(final TestContext context) {
    return TestPlayers.join(context, TestPlayerSpec.at(PLAYER).declaring(AwarenessPayload.ID.id()));
  }

  static List<AwarenessPayload> received(final ServerPlayerEntity player) {
    final List<AwarenessPayload> payloads =
        ReceivedPackets.payloads(player, AwarenessPayload.class);
    ReceivedPackets.forget(player);
    return payloads;
  }
}
