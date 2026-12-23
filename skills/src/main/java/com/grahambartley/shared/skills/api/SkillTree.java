package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public final class SkillTree {

  public static final Codec<SkillTree> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Identifier.CODEC.fieldOf("pool").forGetter(SkillTree::pool),
                      Identifier.CODEC.optionalFieldOf("condition").forGetter(SkillTree::condition),
                      ExtraData.CODEC
                          .optionalFieldOf("extra", ExtraData.EMPTY)
                          .forGetter(SkillTree::extra))
                  .apply(instance, SkillTree::new));

  private final Identifier pool;
  private final Optional<Identifier> condition;
  private final ExtraData extra;

  private SkillTree(
      final Identifier pool, final Optional<Identifier> condition, final ExtraData extra) {
    this.pool = pool;
    this.condition = condition;
    this.extra = extra;
  }

  public Identifier pool() {
    return pool;
  }

  public Optional<Identifier> condition() {
    return condition;
  }

  public boolean isOpenTo(final PlayerEntity player) {
    return condition.map(id -> SkillConditions.test(id, player)).orElse(true);
  }

  public ExtraData extra() {
    return extra;
  }
}
