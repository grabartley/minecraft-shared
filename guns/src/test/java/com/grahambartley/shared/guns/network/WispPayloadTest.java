package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class WispPayloadTest {

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  @DisplayName("a wisp arrives the same, with or without the place its barrel ends")
  void roundTrip(final boolean barrel) {
    final WispPayload sent =
        new WispPayload(
            7, barrel, barrel ? Optional.of(new Vec3d(8.0, 9.5, -2.0)) : Optional.empty());
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    WispPayload.CODEC.encode(buf, sent);
    assertEquals(sent, WispPayload.CODEC.decode(buf));
    assertEquals(0, buf.readableBytes());
    assertEquals(Guns.id("wisp"), sent.getId().id());
  }
}
