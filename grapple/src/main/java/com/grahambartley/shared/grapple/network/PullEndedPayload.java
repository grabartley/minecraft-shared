package com.grahambartley.shared.grapple.network;

import com.grahambartley.shared.grapple.Grapple;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record PullEndedPayload(int playerId) implements CustomPayload {

  public static final Id<PullEndedPayload> ID = new Id<>(Grapple.id("pull_ended"));

  public static final PacketCodec<RegistryByteBuf, PullEndedPayload> CODEC =
      PacketCodec.tuple(PacketCodecs.VAR_INT, PullEndedPayload::playerId, PullEndedPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
