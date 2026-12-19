package com.grahambartley.shared.awareness.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FallRuleTest {

  @Test
  void convertsAFallPerSecondToTicks() {
    final FallRule rule = FallRule.of(40, 10.0);
    assertEquals(40, rule.quietTicks());
    assertEquals(0.5, rule.fallPerTick());
  }

  @Test
  void refusesNegativeQuietTime() {
    assertThrows(IllegalArgumentException.class, () -> new FallRule(-1, 1.0));
  }

  @ParameterizedTest
  @ValueSource(doubles = {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY})
  void refusesAFallThatIsNotAboveZeroAndFinite(final double fall) {
    assertThrows(IllegalArgumentException.class, () -> new FallRule(0, fall));
  }
}
