package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record SteadyPayload(boolean steadying) implements CustomPayload {

  public static final Id<SteadyPayload> ID = new Id<>(Guns.id("steady"));
  public static final PacketCodec<RegistryByteBuf, SteadyPayload> CODEC =
      PacketCodec.tuple(PacketCodecs.BOOL, SteadyPayload::steadying, SteadyPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
