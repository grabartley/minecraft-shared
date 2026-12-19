package com.grahambartley.shared.awareness.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.level.AwarenessState;
import com.grahambartley.shared.awareness.level.Crossing;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.Set;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class WireEntryTest {

  private static final Identifier CHANNEL = Identifier.of("heist", "guards");
  private static final WatcherRef GUARD = new WatcherRef.EntityRef(7);

  @ParameterizedTest
  @ValueSource(ints = {1, 50, 99, 100})
  void survivesTheWire(final int value) {
    final WireEntry entry =
        new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, value, AwarenessState.SEARCHING);
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    entry.write(buf);
    assertEquals(entry, WireEntry.read(buf));
    assertEquals(0, buf.readableBytes());
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 101, -1})
  void refusesAValueOutsideOneToOneHundred(final int value) {
    assertThrows(
        IllegalArgumentException.class,
        () -> new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, value, AwarenessState.SUSPICIOUS));
  }

  @Test
  void refusesACalmEntry() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, 5, AwarenessState.CALM));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 101, 255})
  void decodingRefusesAValueOutsideTheRange(final int value) {
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    buf.writeIdentifier(CHANNEL);
    GUARD.write(buf);
    buf.writeBlockPos(BlockPos.ORIGIN);
    buf.writeByte(value);
    buf.writeByte(AwarenessState.ALERTED.ordinal());
    buf.writeByte(0);
    assertThrows(DecoderException.class, () -> WireEntry.read(buf));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 4, 200})
  void decodingRefusesACalmOrUnknownState(final int state) {
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    buf.writeIdentifier(CHANNEL);
    GUARD.write(buf);
    buf.writeBlockPos(BlockPos.ORIGIN);
    buf.writeByte(40);
    buf.writeByte(state);
    buf.writeByte(0);
    assertThrows(DecoderException.class, () -> WireEntry.read(buf));
  }

  @Test
  void aHigherValueOutranks() {
    final WireEntry high =
        new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, 60, AwarenessState.SEARCHING);
    final WireEntry low =
        new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, 40, AwarenessState.SUSPICIOUS);
    assertTrue(high.outranks(low));
    assertFalse(low.outranks(high));
  }

  @ParameterizedTest
  @EnumSource(
      value = AwarenessState.class,
      names = {"SUSPICIOUS", "SEARCHING"})
  void atTheSameValueTheLaterStateOutranks(final AwarenessState state) {
    final WireEntry entry = new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, 40, state);
    final WireEntry searching =
        new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, 40, AwarenessState.SEARCHING);
    assertFalse(entry.outranks(searching));
    assertEquals(state == AwarenessState.SUSPICIOUS, searching.outranks(entry));
  }

  @Test
  void crossingsSurviveTheWire() {
    final WireEntry entry =
        new WireEntry(
            CHANNEL,
            GUARD,
            BlockPos.ORIGIN,
            100,
            AwarenessState.ALERTED,
            Set.of(Crossing.NOTICED, Crossing.ALERTED));
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    entry.write(buf);
    assertEquals(entry, WireEntry.read(buf));
    assertEquals(0, buf.readableBytes());
  }

  @ParameterizedTest
  @ValueSource(ints = {8, 128})
  void decodingRefusesUnknownCrossingBits(final int bits) {
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    buf.writeIdentifier(CHANNEL);
    GUARD.write(buf);
    buf.writeBlockPos(BlockPos.ORIGIN);
    buf.writeByte(40);
    buf.writeByte(AwarenessState.SUSPICIOUS.ordinal());
    buf.writeByte(bits);
    assertThrows(DecoderException.class, () -> WireEntry.read(buf));
  }

  @Test
  void mergingKeepsTheHigherEntryWithTheCrossingsOfBoth() {
    final Identifier other = Identifier.of("heist", "cameras");
    final WireEntry high =
        new WireEntry(other, GUARD, BlockPos.ORIGIN, 60, AwarenessState.SEARCHING);
    final WireEntry low =
        new WireEntry(
            CHANNEL,
            GUARD,
            BlockPos.ORIGIN,
            5,
            AwarenessState.SUSPICIOUS,
            Set.of(Crossing.NOTICED));
    final WireEntry expected =
        new WireEntry(
            other, GUARD, BlockPos.ORIGIN, 60, AwarenessState.SEARCHING, Set.of(Crossing.NOTICED));
    assertEquals(expected, low.mergedWith(high));
    assertEquals(expected, high.mergedWith(low));
  }

  @Test
  void quietDropsOnlyTheCrossings() {
    final WireEntry noticed =
        new WireEntry(
            CHANNEL,
            GUARD,
            BlockPos.ORIGIN,
            5,
            AwarenessState.SUSPICIOUS,
            Set.of(Crossing.NOTICED));
    assertEquals(
        new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, 5, AwarenessState.SUSPICIOUS),
        noticed.quiet());
  }
}
