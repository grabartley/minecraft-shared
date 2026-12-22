package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.rule.Bloom;
import com.grahambartley.shared.guns.rule.Steadiness;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

public final class Unsteadiness {

  private record Seen(
      Vec3d at,
      long tick,
      int hurtTime,
      long hurtAt,
      boolean walking,
      long movedAt,
      long shakenAt) {}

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
    final boolean hurt = holder.hurtTime > (before == null ? 0 : before.hurtTime());
    final long hurtAt = hurt ? now : before == null ? Ticks.NEVER : before.hurtAt();
    final boolean walking =
        before != null && Steadiness.moving(at.subtract(before.at()).horizontalLength());
    final boolean shaken =
        before == null
            || hurt
            || Steadiness.shaken(
                holder.isOnGround(),
                (int) Math.min(now - hurtAt, Integer.MAX_VALUE),
                stats.integer(GunStat.SHAKEN_TICKS));
    SEEN.put(
        holder,
        new Seen(
            at,
            now,
            holder.hurtTime,
            hurtAt,
            walking,
            walking || shaken ? now : before.movedAt(),
            shaken ? now : before.shakenAt()));
  }

  public static float spread(
      final LivingEntity holder, final GunStats stats, final double aimShare) {
    return spread(holder, stats, aimShare, holder.getWorld().getTime());
  }

  static float spread(
      final LivingEntity holder, final GunStats stats, final double aimShare, final long now) {
    watch(holder, stats, now);
    final Seen seen = SEEN.get(holder);
    final int settle = stats.integer(GunStat.SETTLE_TICKS);
    final double moving = stats.get(GunStat.MOVING_SPREAD);
    final double hip =
        Bloom.hip(
            Steadiness.hip(
                stats.get(GunStat.HIP_SPREAD),
                moving,
                Steadiness.shakenShare(seen.tick() - seen.movedAt(), settle)),
            Blooms.current(holder, stats, now),
            moving);
    final double aimed =
        Steadiness.aimed(
            stats.get(GunStat.AIMED_SPREAD),
            stats.get(GunStat.HIP_SPREAD),
            moving,
            seen.walking(),
            Steadiness.shakenShare(seen.tick() - seen.shakenAt(), settle));
    return Steadiness.spread(hip, aimed, aimShare);
  }
}
