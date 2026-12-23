package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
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

  static final Codec<List<LearnedSkill>> READABLE_CODEC =
      Codec.withAlternative(
              CODEC.<Optional<LearnedSkill>>xmap(Optional::of, Optional::orElseThrow),
              Codec.PASSTHROUGH,
              unreadable -> Optional.empty())
          .listOf()
          .xmap(
              skills -> skills.stream().flatMap(Optional::stream).toList(),
              skills -> skills.stream().map(Optional::of).toList());

  public LearnedSkill {
    paid = Math.max(0, paid);
  }
}
