package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

public record LearnedSkill(Identifier skill, int paid) {

  public static final Codec<LearnedSkill> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Identifier.CODEC.fieldOf("skill").forGetter(LearnedSkill::skill),
                      Codec.INT.optionalFieldOf("paid", 0).forGetter(LearnedSkill::paid))
                  .apply(instance, LearnedSkill::new));

  public LearnedSkill {
    paid = Math.max(0, paid);
  }
}
