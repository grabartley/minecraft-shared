package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import java.util.Map;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunDataPayloadTest {

  @Test
  @DisplayName("the gun data sent to players arrives the same")
  void roundTrip() {
    final GunData data =
        new GunData(
            Map.of(Identifier.of("test", "pistol"), TestGuns.servicePistol()), Map.of(), Map.of());
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    GunDataPayload.CODEC.encode(buf, new GunDataPayload(data));
    assertEquals(new GunDataPayload(data), GunDataPayload.CODEC.decode(buf));
    assertEquals(Guns.id("gun_data"), new GunDataPayload(data).getId().id());
  }
}
