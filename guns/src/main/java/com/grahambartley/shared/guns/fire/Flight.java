package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.rule.Falloff;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.math.Vec3d;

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
    boolean piercesShields,
    int penetration,
    double penetrationLoss,
    GunEffects effects) {

  public static final Flight NONE = of(GunStats.DEFAULTS, GunEffects.NONE);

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
                          .forGetter(Flight::piercesShields),
                      Codec.INT
                          .optionalFieldOf("penetration", (int) GunStat.PENETRATION.defaultValue())
                          .forGetter(Flight::penetration),
                      Codec.DOUBLE
                          .optionalFieldOf(
                              "penetration_loss", GunStat.PENETRATION_LOSS.defaultValue())
                          .forGetter(Flight::penetrationLoss),
                      GunEffects.CODEC
                          .optionalFieldOf("effects", GunEffects.NONE)
                          .forGetter(Flight::effects))
                  .apply(instance, Flight::new));

  public static Flight of(final GunStats stats, final GunEffects effects) {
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
        stats.flag(GunStat.PIERCES_SHIELDS),
        stats.integer(GunStat.PENETRATION),
        stats.get(GunStat.PENETRATION_LOSS),
        effects);
  }

  public double blow(final double travelled) {
    return damage * share(travelled);
  }

  public double throughBlocks(final double damage, final int passed) {
    if (passed <= 0) {
      return damage;
    }
    return damage * Math.pow(1.0 - Math.clamp(penetrationLoss, 0.0, 1.0), passed);
  }

  public double onPart(final double damage, final boolean head) {
    return head ? damage * headDamage : damage;
  }

  public double onArmour(final double damage, final boolean worn) {
    return damage * (worn ? armoured : unarmoured);
  }

  public Optional<Double> armourChange() {
    return armourShare >= 1.0 ? Optional.empty() : Optional.of(Math.max(0.0, armourShare) - 1.0);
  }

  public double share(final double travelled) {
    return Falloff.share(travelled, trueRange, quarterRange, spentRange);
  }

  public boolean spent(final double travelled) {
    return Falloff.spent(travelled, spentRange);
  }

  public Vec3d reach(final Vec3d origin, final Vec3d from, final Vec3d to) {
    if (!spent(to.distanceTo(origin))) {
      return to;
    }
    final Vec3d start = from.subtract(origin);
    final Vec3d step = to.subtract(from);
    final double left = spentRange * spentRange - start.lengthSquared();
    if (left <= 0.0) {
      return from;
    }
    final double along = start.dotProduct(step);
    final double length = step.lengthSquared();
    final double share = (Math.sqrt(along * along + length * left) - along) / length;
    return from.add(step.multiply(Math.min(1.0, share)));
  }
}
