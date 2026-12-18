package com.grahambartley.shared.guns.rule;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;

public record Wear(
    int cleanShots,
    int fouledShots,
    int fouledReloadPercent,
    boolean failures,
    int failureStart,
    int failureStep,
    int failureMax) {

  public enum Stage {
    CLEAN,
    FOULED,
    CHOKED
  }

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

  public Stage stage(final int shots) {
    if (shots <= cleanShots) {
      return Stage.CLEAN;
    }
    return shots <= cleanShots + fouledShots ? Stage.FOULED : Stage.CHOKED;
  }

  public double reloadStretch(final int shots) {
    if (stage(shots) == Stage.CLEAN || fouledShots <= 0) {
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
    if (!failures || stage(nextShot) != Stage.CHOKED) {
      return 0.0;
    }
    final int into = nextShot - cleanShots - fouledShots - 1;
    return Math.min(failureStart + (double) into * failureStep, failureMax) / 100.0;
  }
}
