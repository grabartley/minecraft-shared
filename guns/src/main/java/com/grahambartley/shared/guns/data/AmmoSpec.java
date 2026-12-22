package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record AmmoSpec(ItemMatch items, StatChanges changes, GunEffects effects) {

  public static final Codec<AmmoSpec> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      ItemMatch.CODEC.fieldOf("items").forGetter(AmmoSpec::items),
                      StatChanges.CODEC
                          .optionalFieldOf("changes", StatChanges.NONE)
                          .forGetter(AmmoSpec::changes),
                      GunEffects.CODEC
                          .optionalFieldOf("effects", GunEffects.NONE)
                          .forGetter(AmmoSpec::effects))
                  .apply(instance, AmmoSpec::new));
}
