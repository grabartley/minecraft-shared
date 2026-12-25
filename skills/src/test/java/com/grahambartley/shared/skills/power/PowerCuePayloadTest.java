package com.grahambartley.shared.skills.power;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class PowerCuePayloadTest {

  @Test
  @DisplayName("Every part arrives as it was sent")
  void roundTrip() {
    final RegistryByteBuf buffer =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
    final PowerCuePayload sent = new PowerCuePayload(id("cue"), id("a"), true, 60);
    PowerCuePayload.CODEC.encode(buffer, sent);
    assertEquals(sent, PowerCuePayload.CODEC.decode(buffer));
    assertEquals(0, buffer.readableBytes());
  }
}
