package com.grahambartley.shared.config.network;

import com.grahambartley.shared.config.Config;
import java.util.Optional;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record ConfigSyncPayload(byte[] body) implements CustomPayload {

  public static final Id<ConfigSyncPayload> ID = new Id<>(Config.id("sync"));
  public static final PacketCodec<RegistryByteBuf, ConfigSyncPayload> CODEC =
      PacketCodec.of(
          (payload, buf) -> buf.writeBytes(payload.body()),
          buf -> {
            final byte[] body = new byte[buf.readableBytes()];
            buf.readBytes(body);
            return new ConfigSyncPayload(body);
          });

  public static ConfigSyncPayload of(final WireBatch batch) {
    return new ConfigSyncPayload(ConfigWire.encode(batch));
  }

  public Optional<WireBatch> batch() {
    final Optional<WireBatch> batch = ConfigWire.decode(body);
    if (batch.isEmpty()) {
      Config.LOGGER.warn("Ignored world settings the server sent that do not decode");
    }
    return batch;
  }

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
