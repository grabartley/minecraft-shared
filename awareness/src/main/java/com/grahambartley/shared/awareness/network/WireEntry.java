package com.grahambartley.shared.awareness.network;

import com.grahambartley.shared.awareness.api.AwarenessState;
import com.grahambartley.shared.awareness.level.AwarenessLevel;
import com.grahambartley.shared.awareness.level.Crossing;
import io.netty.handler.codec.DecoderException;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record WireEntry(
    Identifier channel,
    WatcherRef watcher,
    BlockPos eyes,
    int value,
    AwarenessState state,
    Set<Crossing> crossed) {

  public WireEntry {
    eyes = eyes.toImmutable();
    crossed = Set.copyOf(crossed);
    if (value < 1 || value > AwarenessLevel.MAX) {
      throw new IllegalArgumentException("A sent awareness value is from 1 to 100: " + value);
    }
    if (state == AwarenessState.CALM) {
      throw new IllegalArgumentException("A calm watcher is removed, never sent");
    }
  }

  public WireEntry(
      final Identifier channel,
      final WatcherRef watcher,
      final BlockPos eyes,
      final int value,
      final AwarenessState state) {
    this(channel, watcher, eyes, value, state, Set.of());
  }

  public static WireEntry read(final PacketByteBuf buf) {
    final Identifier channel = buf.readIdentifier();
    final WatcherRef watcher = WatcherRef.read(buf);
    final BlockPos eyes = buf.readBlockPos();
    final int value = buf.readUnsignedByte();
    final int state = buf.readUnsignedByte();
    final int crossed = buf.readUnsignedByte();
    try {
      return new WireEntry(channel, watcher, eyes, value, state(state), crossings(crossed));
    } catch (final IllegalArgumentException e) {
      throw new DecoderException(e.getMessage(), e);
    }
  }

  public void write(final PacketByteBuf buf) {
    buf.writeIdentifier(channel);
    watcher.write(buf);
    buf.writeBlockPos(eyes);
    buf.writeByte(value);
    buf.writeByte(state.ordinal());
    int bits = 0;
    for (final Crossing crossing : crossed) {
      bits |= 1 << crossing.ordinal();
    }
    buf.writeByte(bits);
  }

  public boolean outranks(final WireEntry other) {
    if (value != other.value) {
      return value > other.value;
    }
    return state.ordinal() > other.state.ordinal();
  }

  public WireEntry mergedWith(final WireEntry other) {
    final WireEntry higher = other.outranks(this) ? other : this;
    final EnumSet<Crossing> both = EnumSet.noneOf(Crossing.class);
    both.addAll(crossed);
    both.addAll(other.crossed);
    return new WireEntry(
        higher.channel, higher.watcher, higher.eyes, higher.value, higher.state, both);
  }

  public WireEntry quiet() {
    return crossed.isEmpty() ? this : new WireEntry(channel, watcher, eyes, value, state);
  }

  private static AwarenessState state(final int ordinal) {
    final AwarenessState[] all = AwarenessState.values();
    if (ordinal >= all.length) {
      throw new DecoderException("Unknown awareness state: " + ordinal);
    }
    return all[ordinal];
  }

  private static Set<Crossing> crossings(final int bits) {
    final Crossing[] all = Crossing.values();
    if (bits >> all.length != 0) {
      throw new DecoderException("Unknown awareness crossing bits: " + bits);
    }
    final EnumSet<Crossing> crossed = EnumSet.noneOf(Crossing.class);
    for (final Crossing crossing : all) {
      if ((bits & 1 << crossing.ordinal()) != 0) {
        crossed.add(crossing);
      }
    }
    return crossed;
  }
}
