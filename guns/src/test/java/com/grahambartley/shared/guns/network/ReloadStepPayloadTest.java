package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class ReloadStepPayloadTest {

  @ParameterizedTest
  @CsvSource({"true, 3, 12, MAIN_HAND", "false, 1, 200, OFF_HAND"})
  @DisplayName("a reload step arrives the same, for the hand that reloads")
  void roundTrip(final boolean mainHand, final int steps, final int ticks, final Hand hand) {
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    final ReloadStepPayload sent = new ReloadStepPayload(mainHand, steps, ticks);
    ReloadStepPayload.CODEC.encode(buf, sent);
    assertEquals(sent, ReloadStepPayload.CODEC.decode(buf));
    assertEquals(hand, sent.hand());
    assertFalse(sent.ended());
    assertEquals(Guns.id("reload_step"), sent.getId().id());
  }

  @Test
  @DisplayName("the end of a reload has no steps left")
  void ended() {
    assertTrue(ReloadStepPayload.ENDED.ended());
  }
}
