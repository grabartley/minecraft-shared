package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.rule.Shake;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class ShakePayloadTest {

  @ParameterizedTest
  @CsvSource({"0.4, 6", "3, 14"})
  @DisplayName("a shake arrives the same")
  void roundTrip(final float degrees, final int ticks) {
    final ShakePayload sent = new ShakePayload(new Shake(degrees, ticks));
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    ShakePayload.CODEC.encode(buf, sent);
    assertEquals(sent, ShakePayload.CODEC.decode(buf));
    assertEquals(0, buf.readableBytes());
    assertEquals(Guns.id("shake"), sent.getId().id());
  }
}
