package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import java.util.Optional;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public record FlashPayload(
    int holder, boolean mainHand, Identifier texture, Optional<Vec3d> barrel, float size)
    implements CustomPayload {

  public static final Id<FlashPayload> ID = new Id<>(Guns.id("flash"));

  public static final PacketCodec<RegistryByteBuf, FlashPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_INT,
          FlashPayload::holder,
          PacketCodecs.BOOL,
          FlashPayload::mainHand,
          Identifier.PACKET_CODEC,
          FlashPayload::texture,
          PacketCodecs.optional(TracerPayload.POINT),
          FlashPayload::barrel,
          PacketCodecs.FLOAT,
          FlashPayload::size,
          FlashPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
