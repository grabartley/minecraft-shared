package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientMovementTest {

  @Test
  @DisplayName("a packet it listens past still reaches the connection")
  void passesPacketsOn() {
    EmbeddedChannel channel = new EmbeddedChannel(new ClientMovement());
    Object packet = new Object();
    channel.writeOutbound(packet);
    assertSame(packet, channel.readOutbound());
  }

  @Test
  @DisplayName("a teleport drops the speed along each axis it sets outright")
  void teleports() {
    Vec3d flying = new Vec3d(0.5, 0.4, -0.3);
    assertEquals(Vec3d.ZERO, ClientMovement.keptThrough(flying, Set.of()));
    assertEquals(
        flying,
        ClientMovement.keptThrough(flying, Set.of(PositionFlag.X, PositionFlag.Y, PositionFlag.Z)));
    assertEquals(
        new Vec3d(0.0, 0.4, 0.0), ClientMovement.keptThrough(flying, Set.of(PositionFlag.Y)));
  }
}
