package com.grahambartley.shared.testserver.grapple;

import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

final class FlyingClient {

  private static final double PACKET_SPEED = 8000.0;
  private static final double AIR_DRAG = 0.91;
  private static final double FALL_DRAG = 0.98;

  private final ServerPlayerEntity player;
  private Vec3d velocity = Vec3d.ZERO;
  private int packetsRead;

  private FlyingClient(final ServerPlayerEntity player) {
    this.player = player;
  }

  static ServerPlayerEntity join(
      final TestContext context, final Vec3d relative, final Identifier... channels) {
    final ServerPlayerEntity player =
        TestPlayers.join(
            context,
            TestPlayerSpec.at(relative)
                .declaring(channels)
                .withoutJoinProtection()
                .withoutPlayerTick());
    final FlyingClient client = new FlyingClient(player);
    TestPlayers.beforeEachTick(player, client::tick);
    return player;
  }

  private void tick() {
    ClientActions.watchSurroundings(player);
    if (player.isAlive()) {
      readPackets();
      move();
    }
    player.networkHandler.tick();
  }

  private void readPackets() {
    final List<Object> packets = ReceivedPackets.all(player);
    for (final Object packet : packets.subList(packetsRead, packets.size())) {
      if (packet instanceof EntityVelocityUpdateS2CPacket pushed
          && pushed.getEntityId() == player.getId()) {
        velocity =
            new Vec3d(pushed.getVelocityX(), pushed.getVelocityY(), pushed.getVelocityZ())
                .multiply(1.0 / PACKET_SPEED);
      } else if (packet instanceof PlayerPositionLookS2CPacket) {
        ClientActions.confirmTeleports(player);
        velocity = Vec3d.ZERO;
      }
    }
    packetsRead = packets.size();
  }

  private void move() {
    final Vec3d moved =
        Entity.adjustMovementForCollisions(
            player, velocity, player.getBoundingBox(), player.getWorld(), List.of());
    final boolean landed = velocity.y < 0.0 && moved.y != velocity.y;
    final Vec3d to = player.getPos().add(moved);
    player.networkHandler.onPlayerMove(
        new PlayerMoveC2SPacket.PositionAndOnGround(to.x, to.y, to.z, landed));
    velocity =
        new Vec3d(
            moved.x * AIR_DRAG,
            ((moved.y == velocity.y ? velocity.y : 0.0) - player.getFinalGravity()) * FALL_DRAG,
            moved.z * AIR_DRAG);
  }
}
