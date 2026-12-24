package com.grahambartley.shared.grapple.server;

import com.grahambartley.shared.grapple.mixin.ServerPlayNetworkHandlerAccessor;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

final class PlayerMover {

  private PlayerMover() {}

  static void carry(final ServerPlayerEntity player, final Vec3d velocity) {
    player.setVelocity(velocity);
    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player.getId(), velocity));
    ((ServerPlayNetworkHandlerAccessor) player.networkHandler).gbGrapple$setFloatingTicks(0);
  }

  static void standAt(final ServerPlayerEntity player, final Vec3d standing) {
    carry(player, Vec3d.ZERO);
    player.onLanding();
    player.networkHandler.requestTeleport(
        standing.getX(),
        standing.getY(),
        standing.getZ(),
        player.getYaw(),
        player.getPitch(),
        PositionFlag.ROT);
  }
}
