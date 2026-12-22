package com.grahambartley.shared.gore.api;

import com.grahambartley.shared.gore.sever.BodyRuleData;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.Entity;

public record BodyRule(
    boolean maimable,
    boolean onlyWhenStaggered,
    float chanceScale,
    Cutting cutting,
    boolean bitesWithoutArms,
    boolean standsWhenMaimed) {

  public static final BodyRule DEFAULT =
      new BodyRule(false, false, 1.0F, Cutting.WEAPON, false, false);

  public static final Codec<BodyRule> CODEC =
      RecordCodecBuilder.<BodyRule>create(
              instance ->
                  instance
                      .group(
                          Codec.BOOL.fieldOf("maimable").forGetter(BodyRule::maimable),
                          Codec.BOOL
                              .optionalFieldOf("only_when_staggered", false)
                              .forGetter(BodyRule::onlyWhenStaggered),
                          Codec.floatRange(0.0F, 1.0F)
                              .optionalFieldOf("chance_scale", 1.0F)
                              .forGetter(BodyRule::chanceScale),
                          Cutting.CODEC
                              .optionalFieldOf("cutting", Cutting.WEAPON)
                              .forGetter(BodyRule::cutting),
                          Codec.BOOL
                              .optionalFieldOf("bites_without_arms", false)
                              .forGetter(BodyRule::bitesWithoutArms),
                          Codec.BOOL
                              .optionalFieldOf("stands_when_maimed", false)
                              .forGetter(BodyRule::standsWhenMaimed))
                      .apply(instance, BodyRule::new))
          .validate(BodyRule::check);

  public static BodyRule of(final Entity entity) {
    return BodyRuleData.rule(entity.getWorld().getRegistryManager(), entity.getType());
  }

  static DataResult<BodyRule> check(final BodyRule rule) {
    if (!rule.maimable
        && (rule.onlyWhenStaggered || rule.chanceScale != 1.0F || rule.standsWhenMaimed)) {
      return DataResult.error(
          () ->
              "a body that cannot be maimed takes no only_when_staggered, chance_scale or"
                  + " stands_when_maimed, got "
                  + rule);
    }
    return DataResult.success(rule);
  }
}
