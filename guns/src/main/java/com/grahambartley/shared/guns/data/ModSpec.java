package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.Identifier;

public record ModSpec(
    ItemMatch items,
    String slot,
    StatChanges changes,
    Optional<Identifier> worn,
    GunEffects effects) {

  public static final Codec<ModSpec> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      ItemMatch.CODEC.fieldOf("items").forGetter(ModSpec::items),
                      Codec.STRING.fieldOf("slot").forGetter(ModSpec::slot),
                      StatChanges.CODEC
                          .optionalFieldOf("changes", StatChanges.NONE)
                          .forGetter(ModSpec::changes),
                      Identifier.CODEC.optionalFieldOf("worn").forGetter(ModSpec::worn),
                      GunEffects.CODEC
                          .optionalFieldOf("effects", GunEffects.NONE)
                          .forGetter(ModSpec::effects))
                  .apply(instance, ModSpec::new));
}
