package com.grahambartley.shared.animation.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.animation.Animation;
import com.grahambartley.shared.animation.api.ClipChannel;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StopClipPayloadTest {

  @Test
  @DisplayName("a stop arrives with its player and channel")
  void roundTrip() {
    final StopClipPayload sent = new StopClipPayload(42, ClipChannel.ACTION.id());
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
    StopClipPayload.CODEC.encode(buf, sent);
    assertEquals(sent, StopClipPayload.CODEC.decode(buf));
    assertEquals(Animation.id("stop_clip"), sent.getId().id());
  }
}
