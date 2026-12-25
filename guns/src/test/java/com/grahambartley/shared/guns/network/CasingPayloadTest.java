package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class CasingPayloadTest {

  @ParameterizedTest
  @CsvSource({"true, 1, 10, false", "false, 6, 0, true"})
  @DisplayName("thrown out casings arrive the same")
  void roundTrip(final boolean mainHand, final int count, final int delay, final boolean dropped) {
    final CasingPayload sent =
        new CasingPayload(
            7, mainHand, Items.GOLD_NUGGET, Identifier.of("a", "clink"), count, delay, dropped);
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    CasingPayload.CODEC.encode(buf, sent);
    assertEquals(sent, CasingPayload.CODEC.decode(buf));
    assertEquals(0, buf.readableBytes());
    assertEquals(Guns.id("casing"), sent.getId().id());
  }
}
