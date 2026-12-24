package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;

public record OwnSmokePayload(ParticleS2CPacket particles) implements CustomPayload {

  public static final Id<OwnSmokePayload> ID = new Id<>(Guns.id("own_smoke"));

  public static final PacketCodec<RegistryByteBuf, OwnSmokePayload> CODEC =
      ParticleS2CPacket.CODEC.xmap(OwnSmokePayload::new, OwnSmokePayload::particles);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
