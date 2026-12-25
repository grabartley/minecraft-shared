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
class SteadyPayloadTest {

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  @DisplayName("the start or stop arrives the same")
  void roundTrip(final boolean steadying) {
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    SteadyPayload.CODEC.encode(buf, new SteadyPayload(steadying));
    assertEquals(new SteadyPayload(steadying), SteadyPayload.CODEC.decode(buf));
    assertEquals(Guns.id("steady"), new SteadyPayload(steadying).getId().id());
  }
}
