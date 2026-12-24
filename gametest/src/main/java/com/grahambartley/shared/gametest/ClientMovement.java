package com.grahambartley.shared.gametest;

import com.grahambartley.shared.gametest.mixin.EntityCollisionInvoker;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Set;
import net.minecraft.network.packet.c2s.common.KeepAliveC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.common.KeepAliveS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

final class ClientMovement extends ChannelOutboundHandlerAdapter {

  private final Queue<Object> unanswered = new ArrayDeque<>();
  private Vec3d velocity = Vec3d.ZERO;
  private boolean onGround;

  @Override
  public void write(ChannelHandlerContext context, Object packet, ChannelPromise promise)
      throws Exception {
    if (packet instanceof EntityVelocityUpdateS2CPacket
        || packet instanceof ExplosionS2CPacket
        || packet instanceof PlayerPositionLookS2CPacket
        || packet instanceof KeepAliveS2CPacket) {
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
      switch (unanswered.remove()) {
        case PlayerPositionLookS2CPacket teleport -> {
          ClientActions.confirmTeleports(player);
          velocity = keptThrough(velocity, teleport.getFlags());
        }
        case EntityVelocityUpdateS2CPacket pushed when pushed.getEntityId() == player.getId() ->
            velocity =
                new Vec3d(pushed.getVelocityX(), pushed.getVelocityY(), pushed.getVelocityZ());
        case ExplosionS2CPacket blast ->
            velocity =
                velocity.add(
                    blast.getPlayerVelocityX(),
                    blast.getPlayerVelocityY(),
                    blast.getPlayerVelocityZ());
        case KeepAliveS2CPacket asked ->
            player.networkHandler.onKeepAlive(new KeepAliveC2SPacket(asked.getId()));
        default -> {}
      }
    }
  }

  static Vec3d keptThrough(Vec3d velocity, Set<PositionFlag> relative) {
    return new Vec3d(
        relative.contains(PositionFlag.X) ? velocity.x : 0.0,
        relative.contains(PositionFlag.Y) ? velocity.y : 0.0,
        relative.contains(PositionFlag.Z) ? velocity.z : 0.0);
  }

  private void move(ServerPlayerEntity player) {
    velocity = ClientPhysics.settled(velocity);
    float drag = ClientPhysics.dragUnder(player, onGround);
    player.setOnGround(onGround);
    Vec3d moved = ((EntityCollisionInvoker) player).gbGametest$collide(velocity);
    onGround = velocity.y < 0.0 && moved.y != velocity.y;
    Vec3d to = player.getPos().add(moved);
    player.networkHandler.onPlayerMove(
        new PlayerMoveC2SPacket.PositionAndOnGround(to.x, to.y, to.z, onGround));
    velocity = ClientPhysics.afterMoving(player, velocity, moved, drag);
  }
}
