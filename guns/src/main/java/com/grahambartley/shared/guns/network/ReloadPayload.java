package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record ReloadPayload() implements CustomPayload {

  public static final ReloadPayload INSTANCE = new ReloadPayload();
  public static final Id<ReloadPayload> ID = new Id<>(Guns.id("reload"));
  public static final PacketCodec<RegistryByteBuf, ReloadPayload> CODEC =
      PacketCodec.unit(INSTANCE);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
