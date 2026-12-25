package com.grahambartley.shared.skills.power;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.api.PowerHeading;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class UsePowerPayloadTest {

  @Test
  @DisplayName("Every part arrives as it was sent")
  void roundTrip() {
    final RegistryByteBuf buffer =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
    final UsePowerPayload sent = new UsePowerPayload(id("pool"), 4, PowerHeading.RIGHT);
    UsePowerPayload.CODEC.encode(buffer, sent);
    assertEquals(sent, UsePowerPayload.CODEC.decode(buffer));
    assertEquals(0, buffer.readableBytes());
  }
}
