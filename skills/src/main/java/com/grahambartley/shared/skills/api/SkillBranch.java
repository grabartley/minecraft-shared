package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.Identifier;

public final class SkillBranch {

  public static final Codec<SkillBranch> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Identifier.CODEC.fieldOf("tree").forGetter(SkillBranch::tree),
                      Codec.INT.optionalFieldOf("order", 0).forGetter(SkillBranch::order),
                      Identifier.CODEC.optionalFieldOf("emblem").forGetter(SkillBranch::emblem),
                      Codec.BOOL
                          .optionalFieldOf("learnable", true)
                          .forGetter(SkillBranch::learnable),
                      ExtraData.CODEC
                          .optionalFieldOf("extra", ExtraData.EMPTY)
                          .forGetter(SkillBranch::extra))
                  .apply(instance, SkillBranch::new));

  private final Identifier tree;
  private final int order;
  private final Optional<Identifier> emblem;
  private final boolean learnable;
  private final ExtraData extra;

  private SkillBranch(
      final Identifier tree,
      final int order,
      final Optional<Identifier> emblem,
      final boolean learnable,
      final ExtraData extra) {
    this.tree = tree;
    this.order = order;
    this.emblem = emblem;
    this.learnable = learnable;
    this.extra = extra;
  }

  public Identifier tree() {
    return tree;
  }

  public int order() {
    return order;
  }

  public Optional<Identifier> emblem() {
    return emblem;
  }

  public boolean learnable() {
    return learnable;
  }

  public ExtraData extra() {
    return extra;
  }
}
