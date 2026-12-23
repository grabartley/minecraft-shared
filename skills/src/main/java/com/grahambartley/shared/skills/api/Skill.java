package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;

public final class Skill {

  public static final int MAX_RANKS = 3;
  public static final int MAX_COLUMN = 31;
  public static final int MAX_ROW = 31;

  public static final Codec<Skill> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Identifier.CODEC.fieldOf("branch").forGetter(Skill::branch),
                      Identifier.CODEC.fieldOf("icon").forGetter(Skill::icon),
                      Codec.intRange(0, MAX_COLUMN).fieldOf("column").forGetter(Skill::column),
                      Codec.intRange(0, MAX_ROW).fieldOf("row").forGetter(Skill::row),
                      Identifier.CODEC
                          .listOf()
                          .optionalFieldOf("requires", List.of())
                          .forGetter(Skill::requires),
                      SkillRank.CODEC.listOf(1, MAX_RANKS).fieldOf("ranks").forGetter(Skill::ranks),
                      Power.CODEC.optionalFieldOf("power").forGetter(Skill::power),
                      ExtraData.CODEC
                          .optionalFieldOf("extra", ExtraData.EMPTY)
                          .forGetter(Skill::extra))
                  .apply(instance, Skill::new));

  private final Identifier branch;
  private final Identifier icon;
  private final int column;
  private final int row;
  private final List<Identifier> requires;
  private final List<SkillRank> ranks;
  private final Optional<Power> power;
  private final ExtraData extra;

  private Skill(
      final Identifier branch,
      final Identifier icon,
      final int column,
      final int row,
      final List<Identifier> requires,
      final List<SkillRank> ranks,
      final Optional<Power> power,
      final ExtraData extra) {
    this.branch = branch;
    this.icon = icon;
    this.column = column;
    this.row = row;
    this.requires = List.copyOf(requires);
    this.ranks = List.copyOf(ranks);
    this.power = power;
    this.extra = extra;
  }

  public Identifier branch() {
    return branch;
  }

  public Identifier icon() {
    return icon;
  }

  public int column() {
    return column;
  }

  public int row() {
    return row;
  }

  public List<Identifier> requires() {
    return requires;
  }

  public List<SkillRank> ranks() {
    return ranks;
  }

  public int maxRank() {
    return ranks.size();
  }

  public Optional<SkillRank> rank(final int rank) {
    return rank < 1 ? Optional.empty() : Optional.of(ranks.get(Math.min(rank, ranks.size()) - 1));
  }

  public Optional<Power> power() {
    return power;
  }

  public ExtraData extra() {
    return extra;
  }
}
