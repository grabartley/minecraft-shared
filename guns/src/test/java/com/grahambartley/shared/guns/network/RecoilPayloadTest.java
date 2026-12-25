package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.rule.RecoilKick;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class RecoilPayloadTest {

  @ParameterizedTest
  @CsvSource({"0, 0, 0, 0", "2.5, -0.6, 10, 1.5", "12, 3, 40, 0"})
  @DisplayName("a kick, its settle time and the shooter's bloom arrive the same")
  void roundTrip(final float up, final float side, final int settleTicks, final float bloom) {
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    final RecoilPayload sent = new RecoilPayload(up, side, settleTicks, bloom);
    RecoilPayload.CODEC.encode(buf, sent);
    assertEquals(sent, RecoilPayload.CODEC.decode(buf));
    assertEquals(Guns.id("recoil"), sent.getId().id());
  }

  @Test
  @DisplayName("a payload made from a kick gives the same kick back")
  void fromKick() {
    final RecoilKick kick = new RecoilKick(2.0F, -0.5F);
    final RecoilPayload payload = new RecoilPayload(kick, 6, 1.25);
    assertEquals(kick, payload.kick());
    assertEquals(6, payload.settleTicks());
    assertEquals(1.25F, payload.bloom());
  }
}
