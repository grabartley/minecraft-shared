package com.grahambartley.shared.awareness.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.stream.Stream;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class WatcherRefTest {

  static Stream<WatcherRef> refs() {
    return Stream.of(
        new WatcherRef.EntityRef(0),
        new WatcherRef.EntityRef(123_456),
        new WatcherRef.BlockRef(new BlockPos(-30_000, -64, 29_999)),
        new WatcherRef.BlockRef(BlockPos.ORIGIN));
  }

  @ParameterizedTest
  @MethodSource("refs")
  void survivesTheWire(final WatcherRef ref) {
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    ref.write(buf);
    assertEquals(ref, WatcherRef.read(buf));
    assertEquals(0, buf.readableBytes());
  }

  @Test
  void refusesAnUnknownKind() {
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    buf.writeByte(7);
    assertThrows(DecoderException.class, () -> WatcherRef.read(buf));
  }

  @Test
  void aBlockRefKeepsItsOwnCopyOfThePosition() {
    final BlockPos.Mutable moving = new BlockPos.Mutable(1, 2, 3);
    final WatcherRef.BlockRef ref = new WatcherRef.BlockRef(moving);
    moving.set(9, 9, 9);
    assertEquals(new BlockPos(1, 2, 3), ref.at());
  }
}
