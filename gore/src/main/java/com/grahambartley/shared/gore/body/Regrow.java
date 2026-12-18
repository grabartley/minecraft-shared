package com.grahambartley.shared.gore.body;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

public record Regrow(int left, int total) {

  public static final Codec<Regrow> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.intRange(0, Integer.MAX_VALUE).fieldOf("left").forGetter(Regrow::left),
                      Codec.intRange(1, Integer.MAX_VALUE)
                          .fieldOf("total")
                          .forGetter(Regrow::total))
                  .apply(instance, Regrow::new));

  public static final PacketCodec<ByteBuf, Regrow> PACKET_CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_INT, Regrow::left, PacketCodecs.VAR_INT, Regrow::total, Regrow::new);

  public Regrow {
    total = Math.max(1, total);
    left = Math.clamp(left, 0, total);
  }
}
