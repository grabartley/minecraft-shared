package com.grahambartley.shared.awareness.network;

import com.grahambartley.shared.awareness.level.AwarenessLevel;
import com.grahambartley.shared.awareness.level.AwarenessState;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;

public record WireEntry(Identifier channel, WatcherRef watcher, int value, AwarenessState state) {

  public WireEntry {
    if (value < 1 || value > AwarenessLevel.MAX) {
      throw new IllegalArgumentException("A sent awareness value is from 1 to 100: " + value);
    }
    if (state == AwarenessState.CALM) {
      throw new IllegalArgumentException("A calm watcher is removed, never sent");
    }
  }

  public static WireEntry read(final PacketByteBuf buf) {
    final Identifier channel = buf.readIdentifier();
    final WatcherRef watcher = WatcherRef.read(buf);
    final int value = buf.readUnsignedByte();
    final int state = buf.readUnsignedByte();
    try {
      return new WireEntry(channel, watcher, value, AwarenessState.byOrdinal(state));
    } catch (final IllegalArgumentException e) {
      throw new DecoderException(e.getMessage(), e);
    }
  }

  public void write(final PacketByteBuf buf) {
    buf.writeIdentifier(channel);
    watcher.write(buf);
    buf.writeByte(value);
    buf.writeByte(state.ordinal());
  }

  public boolean outranks(final WireEntry other) {
    if (value != other.value) {
      return value > other.value;
    }
    return state.ordinal() > other.state.ordinal();
  }
}
