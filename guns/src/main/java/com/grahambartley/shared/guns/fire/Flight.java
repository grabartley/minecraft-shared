package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.rule.Falloff;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record Flight(
    double damage,
    double trueRange,
    double quarterRange,
    double spentRange,
    double gravity,
    double unarmoured,
    double armoured,
    double armourShare,
    double limbChance,
    double headDamage,
    boolean piercesShields) {

  public static final Flight NONE = of(GunStats.DEFAULTS);

  public static final Codec<Flight> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.DOUBLE.fieldOf("damage").forGetter(Flight::damage),
                      Codec.DOUBLE.fieldOf("true_range").forGetter(Flight::trueRange),
                      Codec.DOUBLE.fieldOf("quarter_range").forGetter(Flight::quarterRange),
                      Codec.DOUBLE.fieldOf("spent_range").forGetter(Flight::spentRange),
                      Codec.DOUBLE.fieldOf("gravity").forGetter(Flight::gravity),
                      Codec.DOUBLE.fieldOf("unarmoured").forGetter(Flight::unarmoured),
                      Codec.DOUBLE.fieldOf("armoured").forGetter(Flight::armoured),
                      Codec.DOUBLE.fieldOf("armour_share").forGetter(Flight::armourShare),
                      Codec.DOUBLE.fieldOf("limb_chance").forGetter(Flight::limbChance),
                      Codec.DOUBLE
                          .optionalFieldOf("head_damage", 1.0)
                          .forGetter(Flight::headDamage),
                      Codec.BOOL
                          .optionalFieldOf("pierces_shields", false)
                          .forGetter(Flight::piercesShields))
                  .apply(instance, Flight::new));

  public static Flight of(final GunStats stats) {
    return new Flight(
        stats.get(GunStat.DAMAGE),
        stats.get(GunStat.TRUE_RANGE),
        stats.get(GunStat.QUARTER_RANGE),
        stats.get(GunStat.SPENT_RANGE),
        stats.get(GunStat.GRAVITY),
        stats.get(GunStat.UNARMOURED_DAMAGE),
        stats.get(GunStat.ARMOURED_DAMAGE),
        stats.get(GunStat.ARMOUR_SHARE),
        stats.get(GunStat.LIMB_CHANCE),
        stats.get(GunStat.HEAD_DAMAGE),
        stats.flag(GunStat.PIERCES_SHIELDS));
  }

  public double blow(final double travelled) {
    return damage * share(travelled);
  }

  public double onPart(final double damage, final boolean head) {
    return head ? damage * headDamage : damage;
  }

  public double share(final double travelled) {
    return Falloff.share(travelled, trueRange, quarterRange, spentRange);
  }

  public boolean spent(final double travelled) {
    return Falloff.spent(travelled, spentRange);
  }
}
