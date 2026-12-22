package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record TriggerPayload(boolean pulled) implements CustomPayload {

  public static final Id<TriggerPayload> ID = new Id<>(Guns.id("trigger"));
  public static final PacketCodec<RegistryByteBuf, TriggerPayload> CODEC =
      PacketCodec.tuple(PacketCodecs.BOOL, TriggerPayload::pulled, TriggerPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
