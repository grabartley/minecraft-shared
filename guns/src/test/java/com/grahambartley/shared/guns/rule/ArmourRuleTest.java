package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.DoubleUnaryOperator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ArmourRuleTest {

  @ParameterizedTest(name = "{0} damage, armoured {1}: {4}")
  @CsvSource({
    "10, false, 1.0, 0.5, 10.0",
    "10, true, 1.0, 0.5, 5.0",
    "10, false, 0.8, 1.2, 8.0",
    "10, true, 0.8, 1.2, 12.0"
  })
  @DisplayName("a round deals its unarmoured or armoured share by what the target wears")
  void typed(
      final double damage,
      final boolean armoured,
      final double unarmoured,
      final double armouredShare,
      final double dealt) {
    assertEquals(dealt, ArmourRule.typed(damage, armoured, unarmoured, armouredShare), 1.0E-9);
  }

  @ParameterizedTest(name = "full armour keeps {0}, shared armour keeps {1}")
  @CsvSource({"0.5, 0.75", "0.2, 0.6", "0.8, 0.9", "0.36, 0.68"})
  @DisplayName(
      "a piercing round is raised so full armour lets through what the shared armour would")
  void piercing(final double fullKeeps, final double sharedKeeps) {
    final DoubleUnaryOperator full = damage -> damage * fullKeeps;
    final DoubleUnaryOperator shared = damage -> damage * sharedKeeps;
    final double raised = ArmourRule.piercing(10, 0.5, full, shared);
    assertEquals(shared.applyAsDouble(10), full.applyAsDouble(raised), 1.0E-6);
  }

  @Test
  @DisplayName("vanilla style armour that blocks less of a bigger blow still lands on the share")
  void piercingCurve() {
    final DoubleUnaryOperator full = damage -> damage * (1.0 - Math.min(0.8, 8.0 / damage) * 0.5);
    final DoubleUnaryOperator shared = damage -> damage * (1.0 - Math.min(0.4, 4.0 / damage) * 0.5);
    final double raised = ArmourRule.piercing(10, 0.5, full, shared);
    assertEquals(shared.applyAsDouble(10), full.applyAsDouble(raised), 1.0E-3);
  }

  @ParameterizedTest(name = "share {0}, damage {1}")
  @CsvSource({"1.0, 10", "1.5, 10", "0.5, 0", "0.5, -2"})
  @DisplayName("a round that does not pierce, or deals nothing, is left alone")
  void leftAlone(final double share, final double damage) {
    assertEquals(
        damage, ArmourRule.piercing(damage, share, value -> value * 0.5, value -> value), 1.0E-9);
  }

  @Test
  @DisplayName("vanilla diamond armour lets through what half of it would")
  void diamond() {
    final DoubleUnaryOperator full = damage -> diamond(damage, 20, 8);
    final DoubleUnaryOperator shared = damage -> diamond(damage, 10, 4);
    final double raised = ArmourRule.piercing(9, 0.5, full, shared);
    assertEquals(shared.applyAsDouble(9), full.applyAsDouble(raised), 1.0E-6);
  }

  @Test
  @DisplayName("armour that stops everything gets the largest blow the search reaches")
  void stopsEverything() {
    final double raised = ArmourRule.piercing(10, 0.5, value -> 0.0, value -> value * 0.5);
    assertEquals(10.0 * Math.pow(2.0, ArmourRule.WIDENINGS + 1), raised, 1.0E-3);
  }

  private static double diamond(final double damage, final double armour, final double toughness) {
    final double guard = Math.clamp(armour - damage / (2.0 + toughness / 4.0), armour * 0.2, 20.0);
    return damage * (1.0 - guard / 25.0);
  }
}
