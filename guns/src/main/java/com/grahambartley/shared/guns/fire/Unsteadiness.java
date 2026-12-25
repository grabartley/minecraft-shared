package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.rule.Steadiness;
import com.grahambartley.shared.guns.state.PerHolder;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

public final class Unsteadiness {

  private record Seen(
      Vec3d at,
      long tick,
      int hurtTime,
      long hurtAt,
      boolean walking,
      long walkedAt,
      long movedAt,
      long shakenAt) {}

  private static final PerHolder<LivingEntity, Seen> SEEN = new PerHolder<>();

  private Unsteadiness() {}

  public static void watch(final LivingEntity holder, final GunStats stats) {
    watch(holder, stats, holder.getWorld().getTime());
  }

  static void watch(final LivingEntity holder, final GunStats stats, final long now) {
    final Seen before = SEEN.get(holder).orElse(null);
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
            walking ? now : before == null ? Ticks.NEVER : before.walkedAt(),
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
    final Seen seen = SEEN.get(holder).orElseThrow();
    final int settle = stats.integer(GunStat.SETTLE_TICKS);
    final double moving = stats.get(GunStat.MOVING_SPREAD);
    final double hip =
        Blooms.hip(
            Steadiness.settling(
                stats.get(GunStat.HIP_SPREAD),
                moving,
                Steadiness.shakenShare(seen.tick() - seen.movedAt(), settle)),
            Blooms.current(holder, stats, now),
            moving);
    final double aimed =
        Steadiness.settling(
            onFoot(
                stats,
                seen.walking(),
                Steadiness.shakenShare(seen.tick() - seen.walkedAt(), settle)),
            moving,
            Steadiness.shakenShare(seen.tick() - seen.shakenAt(), settle));
    return Steadiness.spread(hip, aimed, aimShare);
  }

  private static double onFoot(
      final GunStats stats, final boolean walking, final double walkedShare) {
    final double still = stats.get(GunStat.AIMED_SPREAD);
    final double moving = stats.get(GunStat.AIMED_MOVING_SPREAD);
    return moving > 0.0
        ? Steadiness.settling(still, moving, walkedShare)
        : Steadiness.walking(still, stats.get(GunStat.HIP_SPREAD), walking);
  }
}
