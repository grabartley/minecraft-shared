package com.grahambartley.shared.awareness.network;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.BlockPos;

public sealed interface WatcherRef permits WatcherRef.EntityRef, WatcherRef.BlockRef {

  int ENTITY = 0;
  int BLOCK = 1;

  static WatcherRef read(final PacketByteBuf buf) {
    final int kind = buf.readByte();
    return switch (kind) {
      case ENTITY -> new EntityRef(buf.readVarInt());
      case BLOCK -> new BlockRef(buf.readBlockPos());
      default -> throw new DecoderException("Unknown watcher kind " + kind);
    };
  }

  void write(PacketByteBuf buf);

  record EntityRef(int networkId) implements WatcherRef {

    @Override
    public void write(final PacketByteBuf buf) {
      buf.writeByte(ENTITY);
      buf.writeVarInt(networkId);
    }
  }

  record BlockRef(BlockPos at) implements WatcherRef {

    public BlockRef {
      at = at.toImmutable();
    }

    @Override
    public void write(final PacketByteBuf buf) {
      buf.writeByte(BLOCK);
      buf.writeBlockPos(at);
    }
  }
}
