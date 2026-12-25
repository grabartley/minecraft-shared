package com.grahambartley.shared.menus.recipe;

import static com.grahambartley.shared.menus.TestRecipes.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class FillGridPayloadTest {

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void arrivesAsItWasSent(final boolean asManyAsFit) {
    final RegistryByteBuf buffer =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
    final FillGridPayload sent = new FillGridPayload(id("path/recipe"), asManyAsFit);
    FillGridPayload.CODEC.encode(buffer, sent);
    assertEquals(sent, FillGridPayload.CODEC.decode(buffer));
  }
}
