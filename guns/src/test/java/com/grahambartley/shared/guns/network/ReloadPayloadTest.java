package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ReloadPayloadTest {

  @Test
  @DisplayName("the reload key press carries no data and arrives as the one instance")
  void roundTrip() {
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    ReloadPayload.CODEC.encode(buf, ReloadPayload.INSTANCE);
    assertEquals(0, buf.readableBytes());
    assertSame(ReloadPayload.INSTANCE, ReloadPayload.CODEC.decode(buf));
    assertEquals(Guns.id("reload"), ReloadPayload.INSTANCE.getId().id());
  }
}
