package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;

public record ModSpec(
    ItemMatch items,
    String slot,
    StatChanges changes,
    Map<Identifier, StatChanges> onGuns,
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
                      Codec.unboundedMap(Identifier.CODEC, StatChanges.CODEC)
                          .optionalFieldOf("on_guns", Map.of())
                          .forGetter(ModSpec::onGuns),
                      Identifier.CODEC.optionalFieldOf("worn").forGetter(ModSpec::worn),
                      GunEffects.CODEC
                          .optionalFieldOf("effects", GunEffects.NONE)
                          .forGetter(ModSpec::effects))
                  .apply(instance, ModSpec::new));

  public ModSpec {
    onGuns = Map.copyOf(onGuns);
  }

  public StatChanges changesOn(final Identifier gun) {
    return changes.overriddenBy(onGuns.getOrDefault(gun, StatChanges.NONE));
  }
}
