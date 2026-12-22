package com.grahambartley.shared.gore.spray;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.Spray;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record SprayPayload(
    int entityId, Spray spray, float sprayYaw, float entryShare, boolean sever)
    implements CustomPayload {

  public static final CustomPayload.Id<SprayPayload> ID = new CustomPayload.Id<>(Gore.id("spray"));

  public static final PacketCodec<ByteBuf, SprayPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_INT,
          SprayPayload::entityId,
          Spray.PACKET_CODEC,
          SprayPayload::spray,
          PacketCodecs.FLOAT,
          SprayPayload::sprayYaw,
          PacketCodecs.FLOAT,
          SprayPayload::entryShare,
          PacketCodecs.BOOL,
          SprayPayload::sever,
          SprayPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
