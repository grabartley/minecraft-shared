package com.grahambartley.shared.gore.body;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

public record LostPart(
    LimbCondition condition, long lostAt, int bleedTicks, Optional<Regrow> regrow) {

  public static final Codec<LostPart> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      LimbCondition.CODEC.fieldOf("condition").forGetter(LostPart::condition),
                      Codec.LONG.fieldOf("lost_at").forGetter(LostPart::lostAt),
                      Codec.intRange(0, Integer.MAX_VALUE)
                          .optionalFieldOf("bleed_ticks", 0)
                          .forGetter(LostPart::bleedTicks),
                      Regrow.CODEC.optionalFieldOf("regrow").forGetter(LostPart::regrow))
                  .apply(instance, LostPart::new));

  public static final PacketCodec<ByteBuf, LostPart> PACKET_CODEC =
      PacketCodec.tuple(
          LimbCondition.PACKET_CODEC,
          LostPart::condition,
          PacketCodecs.VAR_LONG,
          LostPart::lostAt,
          PacketCodecs.VAR_INT,
          LostPart::bleedTicks,
          PacketCodecs.optional(Regrow.PACKET_CODEC),
          LostPart::regrow,
          LostPart::new);

  public static LostPart missing(final long now, final int bleedTicks) {
    return new LostPart(LimbCondition.MISSING, now, bleedTicks, Optional.empty());
  }

  public static LostPart replaced(final long now) {
    return new LostPart(LimbCondition.REPLACED, now, 0, Optional.empty());
  }

  public boolean bleeding(final long now) {
    return condition == LimbCondition.MISSING && now >= lostAt && now < lostAt + bleedTicks;
  }

  public LostPart closed(final long now) {
    return bleeding(now) ? new LostPart(condition, lostAt, (int) (now - lostAt), regrow) : this;
  }

  public LostPart regrowing(final Regrow next) {
    return new LostPart(condition, lostAt, bleedTicks, Optional.of(next));
  }
}
