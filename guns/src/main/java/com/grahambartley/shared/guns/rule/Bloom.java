package com.grahambartley.shared.guns.rule;

public final class Bloom {

  static final double TICKS_PER_SECOND = 20.0;

  private Bloom() {}

  public static double room(final double hipSpread, final double movingSpread) {
    return Math.max(0.0, movingSpread - hipSpread);
  }

  public static double afterShot(
      final double bloom, final double perShot, final double aimShare, final double room) {
    final double hipShare = 1.0 - Math.clamp(aimShare, 0.0, 1.0);
    return Math.min(room, bloom + perShot * hipShare);
  }

  public static double recovered(
      final double bloom, final double perSecond, final long ticksSince) {
    if (ticksSince <= 0) {
      return bloom;
    }
    return Math.max(0.0, bloom - perSecond * ticksSince / TICKS_PER_SECOND);
  }

  public static double hip(final double hip, final double bloom, final double movingSpread) {
    return Math.min(Math.max(hip, movingSpread), hip + bloom);
  }
}
