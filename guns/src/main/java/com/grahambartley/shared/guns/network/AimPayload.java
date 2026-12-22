package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record AimPayload(boolean aiming) implements CustomPayload {

  public static final Id<AimPayload> ID = new Id<>(Guns.id("aim"));
  public static final PacketCodec<RegistryByteBuf, AimPayload> CODEC =
      PacketCodec.tuple(PacketCodecs.BOOL, AimPayload::aiming, AimPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
