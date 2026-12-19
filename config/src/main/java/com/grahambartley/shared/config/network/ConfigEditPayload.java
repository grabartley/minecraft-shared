package com.grahambartley.shared.config.network;

import com.grahambartley.shared.config.Config;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record ConfigEditPayload(byte[] body) implements CustomPayload {

  public static final Id<ConfigEditPayload> ID = new Id<>(Config.id("edit"));
  public static final PacketCodec<RegistryByteBuf, ConfigEditPayload> CODEC =
      PacketCodec.of(
          (payload, buf) -> buf.writeBytes(payload.body()),
          buf -> {
            final byte[] body = new byte[buf.readableBytes()];
            buf.readBytes(body);
            return new ConfigEditPayload(body);
          });

  public static ConfigEditPayload of(final WireBatch batch) {
    return new ConfigEditPayload(ConfigWire.encode(batch));
  }

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
