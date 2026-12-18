package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record RecoilPayload(float degrees, int settleTicks) implements CustomPayload {

  public static final Id<RecoilPayload> ID = new Id<>(Guns.id("recoil"));

  public static final PacketCodec<RegistryByteBuf, RecoilPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.FLOAT,
          RecoilPayload::degrees,
          PacketCodecs.VAR_INT,
          RecoilPayload::settleTicks,
          RecoilPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
