package com.grahambartley.shared.awareness.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.awareness.Awareness;
import com.grahambartley.shared.awareness.level.AwarenessState;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class AwarenessPayloadTest {

  private static final Identifier CHANNEL = Identifier.of("heist", "guards");

  private static RegistryByteBuf buffer() {
    return new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
  }

  @Test
  void survivesTheWire() {
    final AwarenessPayload payload =
        new AwarenessPayload(
            List.of(new WatcherRef.EntityRef(3), new WatcherRef.BlockRef(new BlockPos(1, 2, 3))),
            List.of(
                new WireEntry(
                    CHANNEL,
                    new WatcherRef.EntityRef(9),
                    new BlockPos(4, -12, 7),
                    72,
                    AwarenessState.SEARCHING),
                new WireEntry(
                    CHANNEL,
                    new WatcherRef.BlockRef(new BlockPos(-5, 60, 8)),
                    new BlockPos(-5, 60, 8),
                    100,
                    AwarenessState.ALERTED)));
    final RegistryByteBuf buf = buffer();
    AwarenessPayload.CODEC.encode(buf, payload);
    assertEquals(payload, AwarenessPayload.CODEC.decode(buf));
    assertEquals(0, buf.readableBytes());
  }

  @Test
  void anEmptyPayloadSurvivesTheWire() {
    final AwarenessPayload payload = new AwarenessPayload(List.of(), List.of());
    final RegistryByteBuf buf = buffer();
    AwarenessPayload.CODEC.encode(buf, payload);
    assertEquals(payload, AwarenessPayload.CODEC.decode(buf));
  }

  @Test
  void refusesMoreEntriesThanTheCap() {
    final RegistryByteBuf buf = buffer();
    buf.writeVarInt(AwarenessPayload.MAX_ENTRIES + 1);
    assertThrows(DecoderException.class, () -> AwarenessPayload.CODEC.decode(buf));
  }

  @Test
  void refusesANegativeCount() {
    final RegistryByteBuf buf = buffer();
    buf.writeVarInt(0);
    buf.writeVarInt(-1);
    assertThrows(DecoderException.class, () -> AwarenessPayload.CODEC.decode(buf));
  }

  @Test
  void isBuiltFromAPlan() {
    final WireEntry entry =
        new WireEntry(
            CHANNEL, new WatcherRef.EntityRef(1), BlockPos.ORIGIN, 10, AwarenessState.SUSPICIOUS);
    final WatcherRef gone = new WatcherRef.EntityRef(2);
    final AwarenessPayload payload =
        AwarenessPayload.of(new SyncPlan(List.of(gone), List.of(entry)));
    assertEquals(List.of(entry), payload.updates());
    assertEquals(List.of(gone), payload.removals());
  }

  @Test
  void usesTheModuleSyncId() {
    assertEquals(Awareness.id("sync"), AwarenessPayload.ID.id());
  }
}
