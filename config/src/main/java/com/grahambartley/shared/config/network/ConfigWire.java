package com.grahambartley.shared.config.network;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;

public final class ConfigWire {

  public static final int MAX_MOD_ID = 64;
  public static final int MAX_SETTING_ID = 128;
  public static final int MAX_WORD = 256;
  public static final int MAX_IDENTIFIER = 256;
  public static final int MAX_SETTINGS = 512;
  public static final int MAX_IDS = 4096;

  private static final byte FLAG = 0;
  private static final byte WHOLE = 1;
  private static final byte FRACTION = 2;
  private static final byte WORD = 3;
  private static final byte IDS = 4;
  private static final byte FLAGS = 5;

  private ConfigWire() {}

  public static byte[] encode(final WireBatch batch) {
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    buf.writeString(batch.modId(), MAX_MOD_ID);
    buf.writeVarInt(batch.requestId());
    buf.writeBoolean(batch.full());
    buf.writeVarInt(batch.values().size());
    batch.values().entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .forEach(
            entry -> {
              buf.writeString(entry.getKey(), MAX_SETTING_ID);
              write(buf, entry.getValue());
            });
    final byte[] bytes = new byte[buf.readableBytes()];
    buf.readBytes(bytes);
    return bytes;
  }

  public static Optional<WireBatch> decode(final byte[] body) {
    try {
      final PacketByteBuf buf = new PacketByteBuf(Unpooled.wrappedBuffer(body));
      final String modId = buf.readString(MAX_MOD_ID);
      final int requestId = buf.readVarInt();
      final boolean full = buf.readBoolean();
      final int count = size(buf.readVarInt(), MAX_SETTINGS);
      final Map<String, WireValue> values = new LinkedHashMap<>();
      for (int index = 0; index < count; index++) {
        final String id = buf.readString(MAX_SETTING_ID);
        if (values.put(id, read(buf)) != null) {
          return Optional.empty();
        }
      }
      if (buf.isReadable()) {
        return Optional.empty();
      }
      return Optional.of(new WireBatch(modId, requestId, full, values));
    } catch (RuntimeException error) {
      return Optional.empty();
    }
  }

  private static void write(final PacketByteBuf buf, final WireValue value) {
    switch (value) {
      case WireValue.Flag flag -> {
        buf.writeByte(FLAG);
        buf.writeBoolean(flag.value());
      }
      case WireValue.Whole whole -> {
        buf.writeByte(WHOLE);
        buf.writeInt(whole.value());
      }
      case WireValue.Fraction fraction -> {
        buf.writeByte(FRACTION);
        buf.writeDouble(fraction.value());
      }
      case WireValue.Word word -> {
        buf.writeByte(WORD);
        buf.writeString(word.value(), MAX_WORD);
      }
      case WireValue.Ids ids -> {
        buf.writeByte(IDS);
        buf.writeVarInt(ids.value().size());
        ids.value().forEach(id -> buf.writeString(id.toString(), MAX_IDENTIFIER));
      }
      case WireValue.Flags flags -> {
        buf.writeByte(FLAGS);
        buf.writeVarInt(flags.value().size());
        flags
            .value()
            .forEach(
                (id, on) -> {
                  buf.writeString(id.toString(), MAX_IDENTIFIER);
                  buf.writeBoolean(on);
                });
      }
    }
  }

  private static WireValue read(final PacketByteBuf buf) {
    final byte tag = buf.readByte();
    return switch (tag) {
      case FLAG -> new WireValue.Flag(buf.readBoolean());
      case WHOLE -> new WireValue.Whole(buf.readInt());
      case FRACTION -> new WireValue.Fraction(buf.readDouble());
      case WORD -> new WireValue.Word(buf.readString(MAX_WORD));
      case IDS -> ids(buf);
      case FLAGS -> flags(buf);
      default -> throw new IllegalArgumentException("Unknown value tag " + tag);
    };
  }

  private static WireValue ids(final PacketByteBuf buf) {
    final int count = size(buf.readVarInt(), MAX_IDS);
    final List<Identifier> ids = new ArrayList<>(count);
    for (int index = 0; index < count; index++) {
      ids.add(id(buf));
    }
    return new WireValue.Ids(ids);
  }

  private static WireValue flags(final PacketByteBuf buf) {
    final int count = size(buf.readVarInt(), MAX_IDS);
    final Map<Identifier, Boolean> flags = new LinkedHashMap<>();
    for (int index = 0; index < count; index++) {
      if (flags.put(id(buf), buf.readBoolean()) != null) {
        throw new IllegalArgumentException("An identifier is there twice");
      }
    }
    return new WireValue.Flags(flags);
  }

  private static Identifier id(final PacketByteBuf buf) {
    final Identifier id = Identifier.tryParse(buf.readString(MAX_IDENTIFIER));
    if (id == null) {
      throw new IllegalArgumentException("Bad identifier");
    }
    return id;
  }

  private static int size(final int size, final int max) {
    if (size < 0 || size > max) {
      throw new IllegalArgumentException("Size " + size + " is over the cap of " + max);
    }
    return size;
  }
}
