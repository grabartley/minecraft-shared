package com.grahambartley.shared.config.network;

import com.grahambartley.shared.config.Config;
import java.util.Optional;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;

public record ConfigReplyPayload(String modId, int requestId, Optional<Text> refusal)
    implements CustomPayload {

  public static final int UNKNOWN_REQUEST = -1;

  public static final Id<ConfigReplyPayload> ID = new Id<>(Config.id("reply"));
  public static final PacketCodec<RegistryByteBuf, ConfigReplyPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.string(ConfigWire.MAX_MOD_ID),
          ConfigReplyPayload::modId,
          PacketCodecs.VAR_INT,
          ConfigReplyPayload::requestId,
          TextCodecs.OPTIONAL_PACKET_CODEC,
          ConfigReplyPayload::refusal,
          ConfigReplyPayload::new);

  public boolean accepted() {
    return refusal.isEmpty();
  }

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
