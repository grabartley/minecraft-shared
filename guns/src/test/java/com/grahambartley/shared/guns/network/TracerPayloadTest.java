package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class TracerPayloadTest {

  @Test
  @DisplayName("a tracer's path, time and colour arrive the same")
  void roundTrip() {
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    final TracerPayload sent =
        new TracerPayload(
            new Vec3d(1.5, 64.0, -3.25),
            List.of(new Vec3d(20.0, 65.0, 0.5), new Vec3d(21.0, 63.0, 0.0)),
            40,
            0xFFB347);
    TracerPayload.CODEC.encode(buf, sent);
    assertEquals(sent, TracerPayload.CODEC.decode(buf));
    assertEquals(Guns.id("tracer"), sent.getId().id());
  }
}
