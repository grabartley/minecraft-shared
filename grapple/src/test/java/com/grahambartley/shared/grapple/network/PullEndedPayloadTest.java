package com.grahambartley.shared.grapple.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PullEndedPayloadTest {

  @Test
  @DisplayName("an ended pull arrives as it was sent")
  void roundTrip() {
    final PullEndedPayload sent = new PullEndedPayload(70_000);
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
    PullEndedPayload.CODEC.encode(buf, sent);
    assertEquals(sent, PullEndedPayload.CODEC.decode(buf));
    assertEquals(0, buf.readableBytes());
    assertEquals(Identifier.of("gb_grapple", "pull_ended"), sent.getId().id());
  }
}
