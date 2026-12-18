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
    int rampShots) {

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
        stats.integer(GunStat.FAILURE_RAMP_SHOTS));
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

  public double failureChance(final int nextShot) {
    if (!failures || stage(nextShot) != Stage.CHOKED) {
      return 0.0;
    }
    final int into = Math.min(nextShot - cleanShots - fouledShots, Math.max(1, rampShots)) - 1;
    return Math.min(1.0, (failureStart + into * failureStep) / 100.0);
  }
}
