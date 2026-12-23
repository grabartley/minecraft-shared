package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.rule.Shake;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record ShakePayload(Shake shake) implements CustomPayload {

  public static final Id<ShakePayload> ID = new Id<>(Guns.id("shake"));

  public static final PacketCodec<RegistryByteBuf, ShakePayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.FLOAT,
          payload -> payload.shake().degrees(),
          PacketCodecs.VAR_INT,
          payload -> payload.shake().ticks(),
          (degrees, ticks) -> new ShakePayload(new Shake(degrees, ticks)));

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
