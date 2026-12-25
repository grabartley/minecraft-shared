package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class OwnSmokePayloadTest {

  @Test
  @DisplayName("the shooter's own smoke arrives with every number the game's particles need")
  void roundTrip() {
    final OwnSmokePayload sent =
        new OwnSmokePayload(
            new ParticleS2CPacket(
                ParticleTypes.LARGE_SMOKE, false, 1.5, 64.25, -3.5, 0.15F, 0.1F, 0.2F, 0.01F, 4));
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    OwnSmokePayload.CODEC.encode(buf, sent);
    final ParticleS2CPacket read = OwnSmokePayload.CODEC.decode(buf).particles();
    assertEquals(0, buf.readableBytes());
    assertEquals(ParticleTypes.LARGE_SMOKE, read.getParameters());
    assertEquals(1.5, read.getX());
    assertEquals(64.25, read.getY());
    assertEquals(-3.5, read.getZ());
    assertEquals(0.15F, read.getOffsetX());
    assertEquals(0.1F, read.getOffsetY());
    assertEquals(0.2F, read.getOffsetZ());
    assertEquals(0.01F, read.getSpeed());
    assertEquals(4, read.getCount());
    assertEquals(Guns.id("own_smoke"), sent.getId().id());
  }
}
