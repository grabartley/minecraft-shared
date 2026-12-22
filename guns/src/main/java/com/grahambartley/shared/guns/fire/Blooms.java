package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.rule.Bloom;
import com.grahambartley.shared.guns.state.PerHolder;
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
    final double room = Bloom.room(stats.get(GunStat.HIP_SPREAD), stats.get(GunStat.MOVING_SPREAD));
    BLOOMS.put(
        holder,
        new Bloomed(
            Bloom.afterShot(current(holder, stats, now), stats.get(GunStat.BLOOM), aimShare, room),
            now));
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
                Bloom.recovered(
                    bloomed.degrees(), stats.get(GunStat.BLOOM_RECOVERY), now - bloomed.at()))
        .orElse(0.0);
  }
}
