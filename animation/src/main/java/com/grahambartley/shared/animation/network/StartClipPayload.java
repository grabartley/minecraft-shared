package com.grahambartley.shared.animation.network;

import com.grahambartley.shared.animation.Animation;
import com.grahambartley.shared.animation.api.ClipPlay;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record StartClipPayload(int entityId, ClipPlay play, int elapsed) implements CustomPayload {

  public static final Id<StartClipPayload> ID = new Id<>(Animation.id("start_clip"));

  public static final PacketCodec<RegistryByteBuf, StartClipPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_INT,
          StartClipPayload::entityId,
          ClipPlays.CODEC,
          StartClipPayload::play,
          PacketCodecs.VAR_INT,
          StartClipPayload::elapsed,
          StartClipPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
