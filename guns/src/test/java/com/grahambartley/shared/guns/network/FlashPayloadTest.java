package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class FlashPayloadTest {

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  @DisplayName("a flash arrives the same, with or without the place its barrel ends")
  void roundTrip(final boolean barrel) {
    final FlashPayload sent =
        new FlashPayload(
            7,
            barrel,
            Identifier.of("a", "textures/flash.png"),
            barrel ? Optional.of(new Vec3d(8.0, 9.5, -2.0)) : Optional.empty(),
            0.4F);
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    FlashPayload.CODEC.encode(buf, sent);
    assertEquals(sent, FlashPayload.CODEC.decode(buf));
    assertEquals(0, buf.readableBytes());
    assertEquals(Guns.id("flash"), sent.getId().id());
  }
}
