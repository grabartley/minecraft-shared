package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class TriggerPayloadTest {

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  @DisplayName("the start or stop arrives the same")
  void roundTrip(final boolean pulled) {
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    TriggerPayload.CODEC.encode(buf, new TriggerPayload(pulled));
    assertEquals(new TriggerPayload(pulled), TriggerPayload.CODEC.decode(buf));
    assertEquals(Guns.id("trigger"), new TriggerPayload(pulled).getId().id());
  }
}
