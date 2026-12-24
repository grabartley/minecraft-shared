package com.grahambartley.shared.grapple.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PullStartedPayloadTest {

  @Test
  @DisplayName("a started pull arrives as it was sent")
  void roundTrip() {
    final PullStartedPayload sent =
        new PullStartedPayload(
            70_000, Identifier.of("test", "pull"), new Vec3d(-1200.25, 71.0, 98765.125));
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
    PullStartedPayload.CODEC.encode(buf, sent);
    assertEquals(sent, PullStartedPayload.CODEC.decode(buf));
    assertEquals(0, buf.readableBytes());
    assertEquals(Identifier.of("gb_grapple", "pull_started"), sent.getId().id());
  }
}
