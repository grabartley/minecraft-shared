package com.grahambartley.shared.guns.rule;

import com.grahambartley.shared.guns.api.Fouling;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;

public record Wear(
    int cleanShots,
    int fouledShots,
    int fouledReloadPercent,
    boolean failures,
    int failureStart,
    int failureStep,
    int failureMax) {

  public static Wear of(final GunStats stats) {
    return new Wear(
        stats.integer(GunStat.CLEAN_SHOTS),
        stats.integer(GunStat.FOULED_SHOTS),
        stats.integer(GunStat.FOULED_RELOAD_PERCENT),
        stats.flag(GunStat.FAILURES),
        stats.integer(GunStat.FAILURE_START),
        stats.integer(GunStat.FAILURE_STEP),
        stats.integer(GunStat.FAILURE_MAX));
  }

  public Fouling fouling(final int shots) {
    if (shots <= cleanShots) {
      return Fouling.CLEAN;
    }
    return shots <= cleanShots + fouledShots ? Fouling.FOULED : Fouling.CHOKED;
  }

  public double reloadStretch(final int shots) {
    if (fouling(shots) == Fouling.CLEAN || fouledShots <= 0) {
      return 1.0;
    }
    final double share = Math.min(1.0, (shots - cleanShots) / (double) fouledShots);
    return 1.0 + share * fouledReloadPercent / 100.0;
  }

  public boolean wears() {
    return cleanShots + fouledShots > 0 || failures;
  }

  public double share(final int shots) {
    final int full = cleanShots + fouledShots + shotsToMax();
    return full <= 0 ? 0.0 : Math.min(1.0, shots / (double) full);
  }

  int shotsToMax() {
    if (!failures || failureStep <= 0 || failureMax <= failureStart) {
      return 1;
    }
    return (int) Math.ceil((failureMax - failureStart) / (double) failureStep) + 1;
  }

  public double failureChance(final int nextShot) {
    if (!failures || fouling(nextShot) != Fouling.CHOKED) {
      return 0.0;
    }
    final int into = nextShot - cleanShots - fouledShots - 1;
    return Math.min(failureStart + (double) into * failureStep, failureMax) / 100.0;
  }
}
