package com.grahambartley.shared.guns.rule;

import java.util.function.DoubleUnaryOperator;

public final class ArmourRule {

  static final int WIDENINGS = 8;
  static final int HALVINGS = 48;

  private ArmourRule() {}

  public static double typed(
      final double damage,
      final boolean armoured,
      final double unarmoured,
      final double armouredShare) {
    return damage * (armoured ? armouredShare : unarmoured);
  }

  public static double piercing(
      final double damage,
      final double armourShare,
      final DoubleUnaryOperator takenThroughFullArmour,
      final DoubleUnaryOperator takenThroughSharedArmour) {
    if (armourShare >= 1.0 || damage <= 0.0) {
      return damage;
    }
    final double wanted = takenThroughSharedArmour.applyAsDouble(damage);
    if (takenThroughFullArmour.applyAsDouble(damage) >= wanted) {
      return damage;
    }
    double low = damage;
    double high = damage * 2.0;
    for (int widening = 0;
        widening < WIDENINGS && takenThroughFullArmour.applyAsDouble(high) < wanted;
        widening++) {
      low = high;
      high *= 2.0;
    }
    for (int halving = 0; halving < HALVINGS; halving++) {
      final double middle = (low + high) / 2.0;
      if (takenThroughFullArmour.applyAsDouble(middle) < wanted) {
        low = middle;
      } else {
        high = middle;
      }
    }
    return high;
  }
}
