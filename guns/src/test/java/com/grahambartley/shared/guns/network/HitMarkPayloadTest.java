package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.rule.HitMark;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class HitMarkPayloadTest {

  @ParameterizedTest
  @EnumSource(HitMark.class)
  @DisplayName("a hit mark and its sound arrive the same")
  void roundTrip(final HitMark mark) {
    final HitMarkPayload sent = new HitMarkPayload(mark, Identifier.of("a", "ding"));
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    HitMarkPayload.CODEC.encode(buf, sent);
    assertEquals(sent, HitMarkPayload.CODEC.decode(buf));
    assertEquals(0, buf.readableBytes());
    assertEquals(Guns.id("hit_mark"), sent.getId().id());
  }
}
