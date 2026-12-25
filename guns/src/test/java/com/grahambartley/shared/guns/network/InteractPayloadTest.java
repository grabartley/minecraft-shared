package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class InteractPayloadTest {

  private static InteractPayload sent(final InteractPayload payload) {
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    InteractPayload.CODEC.encode(buf, payload);
    return InteractPayload.CODEC.decode(buf);
  }

  @Test
  @DisplayName(
      "a block looked at arrives with its face, where it was hit and the prediction sequence")
  void block() {
    final BlockHitResult hit =
        new BlockHitResult(
            new Vec3d(1.5, 64.25, -3.5), Direction.UP, new BlockPos(1, 64, -4), false);
    final InteractPayload arrived = sent(InteractPayload.block(hit, 7));
    assertEquals(hit.getBlockPos(), arrived.block().orElseThrow().getBlockPos());
    assertEquals(hit.getSide(), arrived.block().orElseThrow().getSide());
    assertEquals(hit.getPos(), arrived.block().orElseThrow().getPos());
    assertEquals(7, arrived.sequence());
    assertEquals(InteractPayload.NO_ENTITY, arrived.entity());
  }

  @Test
  @DisplayName("a creature looked at arrives with its id and where it was hit")
  void entity() {
    final InteractPayload arrived = sent(InteractPayload.entity(42, new Vec3d(2, 65.5, 7)));
    assertEquals(Optional.empty(), arrived.block());
    assertEquals(42, arrived.entity());
    assertEquals(new Vec3d(2, 65.5, 7), arrived.at());
  }

  @Test
  @DisplayName("looking at nothing arrives as nothing")
  void nothing() {
    assertEquals(InteractPayload.NOTHING, sent(InteractPayload.NOTHING));
    assertEquals(Guns.id("interact"), InteractPayload.NOTHING.getId().id());
  }
}
