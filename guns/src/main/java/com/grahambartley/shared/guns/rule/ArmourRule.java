package com.grahambartley.shared.guns.rule;

import java.util.Optional;

public final class ArmourRule {

  private ArmourRule() {}

  public static double typed(
      final double damage,
      final boolean armoured,
      final double unarmoured,
      final double armouredShare) {
    return damage * (armoured ? armouredShare : unarmoured);
  }

  public static Optional<Double> shareChange(final double armourShare) {
    return armourShare >= 1.0 ? Optional.empty() : Optional.of(Math.max(0.0, armourShare) - 1.0);
  }
}
