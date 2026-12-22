package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.fire.Ticks;
import com.grahambartley.shared.guns.rule.Readiness;
import net.minecraft.util.Hand;

final class Handling {

  private int slot;
  private Object main;
  private Object off;
  private long mainDrawnAt;
  private long offDrawnAt;
  private boolean sprinting;
  private long sprintEndedAt = Ticks.NEVER;
  private long sprintStartedAt = Ticks.NEVER;

  Handling(
      final int slot,
      final Object main,
      final Object off,
      final boolean sprinting,
      final long now) {
    this.slot = slot;
    this.main = main;
    this.off = off;
    this.mainDrawnAt = now;
    this.offDrawnAt = now;
    this.sprinting = sprinting;
    this.sprintStartedAt = sprinting ? now : Ticks.NEVER;
  }

  void see(
      final int slot,
      final Object main,
      final Object off,
      final boolean sprinting,
      final long now) {
    if (slot != this.slot || main != this.main) {
      this.slot = slot;
      this.main = main;
      mainDrawnAt = now;
    }
    if (off != this.off) {
      this.off = off;
      offDrawnAt = now;
    }
    if (sprinting != this.sprinting) {
      this.sprinting = sprinting;
      if (sprinting) {
        sprintStartedAt = now;
      } else {
        sprintEndedAt = now;
      }
    }
  }

  boolean ready(final Hand hand, final long now, final GunStats stats) {
    final long drawnAt = hand == Hand.MAIN_HAND ? mainDrawnAt : offDrawnAt;
    return Readiness.drawn(now, drawnAt, stats.integer(GunStat.DRAW_TICKS))
        && sprintReady(now, stats);
  }

  boolean sprintReady(final long now, final GunStats stats) {
    return Readiness.sprintReady(
        sprinting, now, sprintEndedAt, stats.integer(GunStat.SPRINT_TO_FIRE_TICKS));
  }

  boolean sprintedSince(final long tick) {
    return Readiness.sprintedSince(tick, sprintStartedAt);
  }
}
