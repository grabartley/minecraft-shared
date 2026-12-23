package com.grahambartley.shared.skills.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collection;

public record Cooldown(long readyAt, int length) {

  static final double LEAST_SHARE_LEFT = 0.2;

  private static final double ROUNDING = 1.0E-6;

  static final Codec<Cooldown> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.LONG.fieldOf("ready_at").forGetter(Cooldown::readyAt),
                      Codec.INT.fieldOf("length").forGetter(Cooldown::length))
                  .apply(instance, Cooldown::new));

  public int ticksLeft(final long now) {
    return (int) Math.clamp(readyAt - now, 0L, Integer.MAX_VALUE);
  }

  public float share(final long now) {
    return length <= 0 ? 0.0F : Math.clamp((float) ticksLeft(now) / length, 0.0F, 1.0F);
  }

  static int shortened(final int ticks, final Collection<Double> cuts) {
    final double left =
        cuts.stream()
            .mapToDouble(cut -> 1.0 - Math.clamp(cut, 0.0, 1.0))
            .reduce(1.0, (first, second) -> first * second);
    return (int) Math.ceil(ticks * Math.max(LEAST_SHARE_LEFT, left) - ROUNDING);
  }
}
