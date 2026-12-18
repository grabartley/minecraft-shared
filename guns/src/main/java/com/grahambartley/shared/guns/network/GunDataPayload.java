package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.data.GunData;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record GunDataPayload(GunData data) implements CustomPayload {

  public static final Id<GunDataPayload> ID = new Id<>(Guns.id("gun_data"));

  public static final PacketCodec<RegistryByteBuf, GunDataPayload> CODEC =
      PacketCodecs.registryCodec(GunData.CODEC).xmap(GunDataPayload::new, GunDataPayload::data);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
