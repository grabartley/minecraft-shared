package com.grahambartley.shared.skills.bar;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class PlacePowerPayloadTest {

  @Test
  @DisplayName("Every part arrives as it was sent")
  void roundTrip() {
    final RegistryByteBuf buffer =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
    final PlacePowerPayload sent = new PlacePowerPayload(id("pool"), 3, Optional.of(id("a")));
    PlacePowerPayload.CODEC.encode(buffer, sent);
    assertEquals(sent, PlacePowerPayload.CODEC.decode(buffer));
    final PlacePowerPayload clear = new PlacePowerPayload(id("pool"), 3, Optional.empty());
    PlacePowerPayload.CODEC.encode(buffer, clear);
    assertEquals(clear, PlacePowerPayload.CODEC.decode(buffer));
    assertEquals(0, buffer.readableBytes());
  }
}
