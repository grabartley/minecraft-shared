package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertSame;

import io.netty.channel.embedded.EmbeddedChannel;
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
}
