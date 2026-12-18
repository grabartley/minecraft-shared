package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.rule.Steadiness;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

public final class Unsteadiness {

  private record Seen(Vec3d at, long tick, long shakenAt) {}

  private static final Map<LivingEntity, Seen> SEEN =
      Collections.synchronizedMap(new WeakHashMap<>());

  private Unsteadiness() {}

  public static void watch(final LivingEntity holder, final GunStats stats) {
    watch(holder, stats, holder.getWorld().getTime());
  }

  static void watch(final LivingEntity holder, final GunStats stats, final long now) {
    final Seen before = SEEN.get(holder);
    if (before != null && before.tick() == now) {
      return;
    }
    final Vec3d at = holder.getPos();
    final double moved = before == null ? 0.0 : at.subtract(before.at()).horizontalLength();
    final boolean shaken =
        Steadiness.shaken(
            moved,
            holder.isOnGround(),
            holder.age - holder.getLastAttackedTime(),
            stats.integer(GunStat.SHAKEN_TICKS));
    SEEN.put(holder, new Seen(at, now, shaken || before == null ? now : before.shakenAt()));
  }

  public static double share(final LivingEntity holder, final GunStats stats, final boolean aims) {
    return share(holder, stats, aims, holder.getWorld().getTime());
  }

  static double share(
      final LivingEntity holder, final GunStats stats, final boolean aims, final long now) {
    if (aims && holder.isSneaking()) {
      return 0.0;
    }
    watch(holder, stats, now);
    final Seen seen = SEEN.get(holder);
    return Steadiness.shakenShare(
        seen.tick() - seen.shakenAt(), stats.integer(GunStat.SETTLE_TICKS));
  }

  public static float spread(final LivingEntity holder, final GunStats stats, final boolean aims) {
    return Steadiness.spread(
        stats.get(GunStat.STEADY_SPREAD),
        stats.get(GunStat.MOVING_SPREAD),
        share(holder, stats, aims));
  }
}
