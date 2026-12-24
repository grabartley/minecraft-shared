package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import java.util.Optional;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.Vec3d;

public record WispPayload(int holder, boolean mainHand, Optional<Vec3d> barrel)
    implements CustomPayload {

  public static final Id<WispPayload> ID = new Id<>(Guns.id("wisp"));

  public static final PacketCodec<RegistryByteBuf, WispPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_INT,
          WispPayload::holder,
          PacketCodecs.BOOL,
          WispPayload::mainHand,
          PacketCodecs.optional(TracerPayload.POINT),
          WispPayload::barrel,
          WispPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
