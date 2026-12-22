package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.rule.Bloom;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.LivingEntity;

public final class Blooms {

  private record Bloomed(double degrees, long at) {}

  private static final Map<LivingEntity, Bloomed> BLOOMS =
      Collections.synchronizedMap(new WeakHashMap<>());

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
    final Bloomed bloomed = BLOOMS.get(holder);
    if (bloomed == null) {
      return 0.0;
    }
    return Bloom.recovered(
        bloomed.degrees(), stats.get(GunStat.BLOOM_RECOVERY), now - bloomed.at());
  }

  public static void clear() {
    BLOOMS.clear();
  }
}
