package com.grahambartley.shared.guns.rule;

public final class Penetration {

  private Penetration() {}

  public static double damage(final double damage, final int passed, final double loss) {
    if (passed <= 0) {
      return damage;
    }
    return damage * Math.pow(1.0 - Math.clamp(loss, 0.0, 1.0), passed);
  }

  public static boolean passes(final boolean penetrable, final int passed, final int most) {
    return penetrable && passed < most;
  }
}
