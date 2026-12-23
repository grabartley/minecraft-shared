package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.fire.Ticks;
import com.grahambartley.shared.guns.rule.Readiness;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;

final class HandTiming {

  private final HeldSlot held = new HeldSlot();
  private Item off;
  private long mainDrawnAt;
  private long offDrawnAt;
  private boolean sprinting;
  private long sprintEndedAt = Ticks.NEVER;
  private long sprintStartedAt = Ticks.NEVER;

  HandTiming(
      final int slot, final Item main, final Item off, final boolean sprinting, final long now) {
    held.changed(slot, main);
    this.off = off;
    this.mainDrawnAt = now;
    this.offDrawnAt = now;
    this.sprinting = sprinting;
    this.sprintStartedAt = sprinting ? now : Ticks.NEVER;
  }

  void see(
      final int slot, final Item main, final Item off, final boolean sprinting, final long now) {
    if (held.changed(slot, main)) {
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

  float sprintRecovery(final long now, final GunStats stats) {
    return Readiness.sprintRecovery(
        sprinting, now, sprintEndedAt, stats.integer(GunStat.SPRINT_TO_FIRE_TICKS));
  }

  boolean sprintedSince(final long tick) {
    return Readiness.sprintedSince(tick, sprintStartedAt);
  }
}
