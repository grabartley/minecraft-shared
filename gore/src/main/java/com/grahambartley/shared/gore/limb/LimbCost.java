package com.grahambartley.shared.gore.limb;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record LimbCost(
    float movementSpeed,
    float jumpStrength,
    float attackSpeed,
    float reach,
    float stepHeight,
    boolean sprint) {

  static final float MIN_PACE = 0.1F;

  static final float MAX_STEP = 1.0F;

  public static final LimbCost NONE = new LimbCost(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, true);

  private static final Codec<Float> SHARE = Codec.floatRange(-1.0F, 0.0F);

  public static final Codec<LimbCost> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      SHARE
                          .optionalFieldOf("movement_speed", 0.0F)
                          .forGetter(LimbCost::movementSpeed),
                      SHARE
                          .optionalFieldOf("jump_strength", 0.0F)
                          .forGetter(LimbCost::jumpStrength),
                      SHARE.optionalFieldOf("attack_speed", 0.0F).forGetter(LimbCost::attackSpeed),
                      SHARE.optionalFieldOf("reach", 0.0F).forGetter(LimbCost::reach),
                      Codec.floatRange(0.0F, MAX_STEP)
                          .optionalFieldOf("step_height", 0.0F)
                          .forGetter(LimbCost::stepHeight),
                      Codec.BOOL.optionalFieldOf("sprint", true).forGetter(LimbCost::sprint))
                  .apply(instance, LimbCost::new));

  public LimbCost plus(final LimbCost other) {
    return new LimbCost(
        floor(movementSpeed + other.movementSpeed),
        floor(jumpStrength + other.jumpStrength),
        floor(attackSpeed + other.attackSpeed),
        floor(reach + other.reach),
        Math.min(MAX_STEP, stepHeight + other.stepHeight),
        sprint && other.sprint);
  }

  public int cooldown(final int baseTicks) {
    return Math.round(baseTicks / Math.max(MIN_PACE, 1.0F + attackSpeed));
  }

  public double reachLoss(final double spread) {
    return spread * -reach;
  }

  private static float floor(final float share) {
    return Math.max(-1.0F, share);
  }
}
