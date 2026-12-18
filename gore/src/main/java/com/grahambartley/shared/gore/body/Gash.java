package com.grahambartley.shared.gore.body;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

public record Gash(long openedAt, int ticks) {

  public static final Gash NONE = new Gash(BodyState.NEVER, 0);

  public static final Codec<Gash> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.LONG.fieldOf("opened_at").forGetter(Gash::openedAt),
                      Codec.intRange(0, Integer.MAX_VALUE).fieldOf("ticks").forGetter(Gash::ticks))
                  .apply(instance, Gash::new));

  public static final PacketCodec<ByteBuf, Gash> PACKET_CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_LONG, Gash::openedAt, PacketCodecs.VAR_INT, Gash::ticks, Gash::new);

  public static Gash open(final long now, final int ticks) {
    return new Gash(now, Math.max(0, ticks));
  }

  public boolean bleeding(final long now) {
    return now >= openedAt && now < openedAt + ticks;
  }

  public Gash closed(final long now) {
    return bleeding(now) ? new Gash(openedAt, (int) (now - openedAt)) : this;
  }
}
