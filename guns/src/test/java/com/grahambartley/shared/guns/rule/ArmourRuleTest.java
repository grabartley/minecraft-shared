package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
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

  @ParameterizedTest(name = "armour share {0}: change {1}")
  @CsvSource({"0.25, -0.75", "0.5, -0.5", "0, -1", "-0.5, -1", "0.99, -0.01"})
  @DisplayName("a piercing round scales the target's armour down to its share for the hit")
  void shareChange(final double share, final double change) {
    assertEquals(change, ArmourRule.shareChange(share).orElseThrow(), 1.0E-9);
  }

  @ParameterizedTest(name = "armour share {0}")
  @CsvSource({"1", "1.5"})
  @DisplayName("a round that counts all of the armour leaves it alone")
  void fullShare(final double share) {
    assertEquals(Optional.empty(), ArmourRule.shareChange(share));
  }
}
