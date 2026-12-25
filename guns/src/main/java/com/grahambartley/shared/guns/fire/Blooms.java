package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.state.PerHolder;
import net.minecraft.SharedConstants;
import net.minecraft.entity.LivingEntity;

public final class Blooms {

  private record Bloomed(double degrees, long at) {}

  private static final PerHolder<LivingEntity, Bloomed> BLOOMS = new PerHolder<>();

  private Blooms() {}

  public static void shot(final LivingEntity holder, final GunStats stats, final double aimShare) {
    shot(holder, stats, aimShare, holder.getWorld().getTime());
  }

  static synchronized void shot(
      final LivingEntity holder, final GunStats stats, final double aimShare, final long now) {
    final double room = room(stats.get(GunStat.HIP_SPREAD), stats.get(GunStat.MOVING_SPREAD));
    BLOOMS.put(
        holder,
        new Bloomed(
            afterShot(current(holder, stats, now), stats.get(GunStat.BLOOM), aimShare, room), now));
  }

  public static void set(final LivingEntity holder, final double degrees) {
    BLOOMS.put(holder, new Bloomed(Math.max(0.0, degrees), holder.getWorld().getTime()));
  }

  public static double current(final LivingEntity holder, final GunStats stats) {
    return current(holder, stats, holder.getWorld().getTime());
  }

  static double current(final LivingEntity holder, final GunStats stats, final long now) {
    return BLOOMS
        .get(holder)
        .map(
            bloomed ->
                recovered(bloomed.degrees(), stats.get(GunStat.BLOOM_RECOVERY), now - bloomed.at()))
        .orElse(0.0);
  }

  static double hip(final double hip, final double bloom, final double movingSpread) {
    return Math.min(Math.max(hip, movingSpread), hip + bloom);
  }

  private static double room(final double hipSpread, final double movingSpread) {
    return Math.max(0.0, movingSpread - hipSpread);
  }

  private static double afterShot(
      final double bloom, final double perShot, final double aimShare, final double room) {
    final double hipShare = 1.0 - Math.clamp(aimShare, 0.0, 1.0);
    return Math.min(room, bloom + perShot * hipShare);
  }

  private static double recovered(
      final double bloom, final double perSecond, final long ticksSince) {
    if (ticksSince <= 0) {
      return bloom;
    }
    return Math.max(0.0, bloom - perSecond * ticksSince / SharedConstants.TICKS_PER_SECOND);
  }
}
