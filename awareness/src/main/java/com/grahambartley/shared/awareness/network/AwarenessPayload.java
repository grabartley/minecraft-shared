package com.grahambartley.shared.awareness.network;

import com.grahambartley.shared.awareness.Awareness;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record AwarenessPayload(List<WatcherRef> removals, List<WireEntry> updates)
    implements CustomPayload {

  public static final int MAX_ENTRIES = 4096;
  public static final Id<AwarenessPayload> ID = new Id<>(Awareness.id("sync"));
  public static final PacketCodec<RegistryByteBuf, AwarenessPayload> CODEC =
      PacketCodec.of(AwarenessPayload::write, AwarenessPayload::read);

  public AwarenessPayload {
    removals = List.copyOf(removals);
    updates = List.copyOf(updates);
  }

  public static AwarenessPayload of(final SyncPlan plan) {
    return new AwarenessPayload(plan.removals(), plan.updates());
  }

  private static AwarenessPayload read(final RegistryByteBuf buf) {
    final List<WatcherRef> removals = readList(buf, WatcherRef::read);
    final List<WireEntry> updates = readList(buf, WireEntry::read);
    return new AwarenessPayload(removals, updates);
  }

  private static <T> List<T> readList(
      final PacketByteBuf buf, final Function<PacketByteBuf, T> reader) {
    final int count = buf.readVarInt();
    if (count < 0 || count > MAX_ENTRIES) {
      throw new DecoderException(
          "Awareness sync holds " + count + " entries, above " + MAX_ENTRIES);
    }
    final List<T> read = new ArrayList<>(count);
    for (int i = 0; i < count; i++) {
      read.add(reader.apply(buf));
    }
    return read;
  }

  private void write(final RegistryByteBuf buf) {
    buf.writeVarInt(removals.size());
    removals.forEach(ref -> ref.write(buf));
    buf.writeVarInt(updates.size());
    updates.forEach(entry -> entry.write(buf));
  }

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
