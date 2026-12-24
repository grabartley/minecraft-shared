package com.grahambartley.shared.gametest;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

final class ClientMovement extends ChannelOutboundHandlerAdapter {

  private static final double AIR_DRAG = 0.91;
  private static final double FALL_DRAG = 0.98;

  private final Queue<Object> unanswered = new ArrayDeque<>();
  private Vec3d velocity = Vec3d.ZERO;

  @Override
  public void write(ChannelHandlerContext context, Object packet, ChannelPromise promise)
      throws Exception {
    if (packet instanceof EntityVelocityUpdateS2CPacket
        || packet instanceof PlayerPositionLookS2CPacket) {
      unanswered.add(packet);
    }
    super.write(context, packet, promise);
  }

  void tick(ServerPlayerEntity player) {
    player.networkHandler.tick();
    ClientActions.watchSurroundings(player);
    answer(player);
    if (player.isAlive() && !player.hasVehicle()) {
      move(player);
    }
  }

  private void answer(ServerPlayerEntity player) {
    while (!unanswered.isEmpty()) {
      Object packet = unanswered.remove();
      if (packet instanceof PlayerPositionLookS2CPacket) {
        ClientActions.confirmTeleports(player);
        velocity = Vec3d.ZERO;
      } else if (packet instanceof EntityVelocityUpdateS2CPacket pushed
          && pushed.getEntityId() == player.getId()) {
        velocity = new Vec3d(pushed.getVelocityX(), pushed.getVelocityY(), pushed.getVelocityZ());
      }
    }
  }

  private void move(ServerPlayerEntity player) {
    Vec3d moved =
        Entity.adjustMovementForCollisions(
            player, velocity, player.getBoundingBox(), player.getWorld(), List.of());
    boolean landed = velocity.y < 0.0 && moved.y != velocity.y;
    Vec3d to = player.getPos().add(moved);
    player.networkHandler.onPlayerMove(
        new PlayerMoveC2SPacket.PositionAndOnGround(to.x, to.y, to.z, landed));
    velocity = slowed(moved, moved.y == velocity.y, player.getFinalGravity());
  }

  static Vec3d slowed(Vec3d moved, boolean freeToFall, double gravity) {
    double rise = freeToFall ? moved.y : 0.0;
    return new Vec3d(moved.x * AIR_DRAG, (rise - gravity) * FALL_DRAG, moved.z * AIR_DRAG);
  }
}
