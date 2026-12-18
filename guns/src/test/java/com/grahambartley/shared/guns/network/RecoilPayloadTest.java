package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class RecoilPayloadTest {

  @ParameterizedTest
  @CsvSource({"0, 0", "2.5, 10", "12, 40"})
  @DisplayName("a kick and its settle time arrive the same")
  void roundTrip(final float degrees, final int settleTicks) {
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    RecoilPayload.CODEC.encode(buf, new RecoilPayload(degrees, settleTicks));
    assertEquals(new RecoilPayload(degrees, settleTicks), RecoilPayload.CODEC.decode(buf));
    assertEquals(Guns.id("recoil"), new RecoilPayload(degrees, settleTicks).getId().id());
  }
}
