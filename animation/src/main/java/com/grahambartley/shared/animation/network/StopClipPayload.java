package com.grahambartley.shared.animation.network;

import com.grahambartley.shared.animation.Animation;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record StopClipPayload(int entityId, Identifier channel) implements CustomPayload {

  public static final Id<StopClipPayload> ID = new Id<>(Animation.id("stop_clip"));

  public static final PacketCodec<RegistryByteBuf, StopClipPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_INT,
          StopClipPayload::entityId,
          Identifier.PACKET_CODEC,
          StopClipPayload::channel,
          StopClipPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
