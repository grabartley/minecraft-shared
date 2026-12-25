package com.grahambartley.shared.guns.rule;

public final class Falloff {

  static final double QUARTER = 0.25;
  static final double THOUSANDTHS = 1000.0;

  private Falloff() {}

  public static double share(
      final double travelled,
      final double trueRange,
      final double quarterRange,
      final double spentRange) {
    if (travelled <= trueRange) {
      return 1.0;
    }
    if (travelled >= spentRange) {
      return 0.0;
    }
    if (quarterRange <= trueRange || quarterRange >= spentRange) {
      return (spentRange - travelled) / (spentRange - trueRange);
    }
    if (travelled <= quarterRange) {
      return 1.0 - (1.0 - QUARTER) * (travelled - trueRange) / (quarterRange - trueRange);
    }
    return QUARTER * (spentRange - travelled) / (spentRange - quarterRange);
  }

  public static boolean spent(final double travelled, final double spentRange) {
    return travelled >= spentRange;
  }

  public static double perSpeed(final double damage, final double speed) {
    final double kept = Math.max(0.0, damage);
    return speed > 0.0 ? kept / speed : kept;
  }

  public static float landed(final double exact, final float dealt) {
    final double rounded = Math.ceil(exact);
    final double damage = rounded > 0.0 ? exact * dealt / rounded : dealt;
    return (float) (Math.round(damage * THOUSANDTHS) / THOUSANDTHS);
  }
}
