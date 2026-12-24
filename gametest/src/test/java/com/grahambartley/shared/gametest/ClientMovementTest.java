package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientMovementTest {

  private static final double GRAVITY = 0.08;
  private static final double CLOSE = 1.0E-9;

  @Test
  @DisplayName("a player in the air drifts slower and falls faster each tick")
  void fallsFreely() {
    Vec3d next = ClientMovement.slowed(new Vec3d(1.0, 0.5, -2.0), true, GRAVITY);
    assertEquals(0.91, next.x, CLOSE);
    assertEquals(0.4116, next.y, CLOSE);
    assertEquals(-1.82, next.z, CLOSE);
  }

  @Test
  @DisplayName("a player stopped by a floor or a ceiling starts falling from rest")
  void stoppedByABlock() {
    assertEquals(
        -0.0784, ClientMovement.slowed(new Vec3d(0.0, -0.3, 0.0), false, GRAVITY).y, CLOSE);
  }

  @Test
  @DisplayName("a packet it listens past still reaches the connection")
  void passesPacketsOn() {
    EmbeddedChannel channel = new EmbeddedChannel(new ClientMovement());
    Object packet = new Object();
    channel.writeOutbound(packet);
    assertSame(packet, channel.readOutbound());
  }
}
