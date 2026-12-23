package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.registry.entry.RegistryEntry;

public record SkillModifier(
    RegistryEntry<EntityAttribute> attribute,
    double amount,
    EntityAttributeModifier.Operation operation) {

  public static final Codec<SkillModifier> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      EntityAttribute.CODEC
                          .fieldOf("attribute")
                          .forGetter(SkillModifier::attribute),
                      Codec.DOUBLE.fieldOf("amount").forGetter(SkillModifier::amount),
                      EntityAttributeModifier.Operation.CODEC
                          .optionalFieldOf("operation", EntityAttributeModifier.Operation.ADD_VALUE)
                          .forGetter(SkillModifier::operation))
                  .apply(instance, SkillModifier::new));
}
