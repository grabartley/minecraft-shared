package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.rule.HitMark;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.function.ValueLists;

public record HitMarkPayload(HitMark mark, Identifier sound) implements CustomPayload {

  public static final Id<HitMarkPayload> ID = new Id<>(Guns.id("hit_mark"));

  public static final PacketCodec<RegistryByteBuf, HitMarkPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.indexed(
              ValueLists.createIdToValueFunction(
                  HitMark::ordinal, HitMark.values(), ValueLists.OutOfBoundsHandling.ZERO),
              HitMark::ordinal),
          HitMarkPayload::mark,
          Identifier.PACKET_CODEC,
          HitMarkPayload::sound,
          HitMarkPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
