package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Identifier;

public final class SkillRank {

  public static final int MAX_COST = 1000;

  public static final Codec<SkillRank> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.intRange(0, MAX_COST).fieldOf("cost").forGetter(SkillRank::cost),
                      SkillModifier.CODEC
                          .listOf()
                          .optionalFieldOf("attributes", List.of())
                          .forGetter(SkillRank::attributes),
                      Codec.unboundedMap(Identifier.CODEC, Codec.DOUBLE)
                          .optionalFieldOf("values", Map.of())
                          .forGetter(SkillRank::values),
                      ExtraData.CODEC
                          .optionalFieldOf("extra", ExtraData.EMPTY)
                          .forGetter(SkillRank::extra))
                  .apply(instance, SkillRank::new));

  private final int cost;
  private final List<SkillModifier> attributes;
  private final Map<Identifier, Double> values;
  private final ExtraData extra;

  private SkillRank(
      final int cost,
      final List<SkillModifier> attributes,
      final Map<Identifier, Double> values,
      final ExtraData extra) {
    this.cost = cost;
    this.attributes = List.copyOf(attributes);
    this.values = Map.copyOf(values);
    this.extra = extra;
  }

  public int cost() {
    return cost;
  }

  public List<SkillModifier> attributes() {
    return attributes;
  }

  public Map<Identifier, Double> values() {
    return values;
  }

  public ExtraData extra() {
    return extra;
  }
}
