package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FalloffTest {

  @ParameterizedTest(name = "{0} blocks: {1}")
  @CsvSource({"0, 1.0", "16, 1.0", "24, 0.5", "28, 0.25", "32, 0.0", "50, 0.0"})
  @DisplayName("with no quarter range a round falls evenly from its true range to nothing")
  void straightLine(final double travelled, final double share) {
    assertEquals(share, Falloff.share(travelled, 16, 0, 32), 1.0E-9);
  }

  @ParameterizedTest(name = "{0} blocks: {1}")
  @CsvSource({
    "0, 1.0",
    "2, 1.0",
    "4, 1.0",
    "6, 0.625",
    "8, 0.25",
    "10, 0.125",
    "12, 0.0",
    "20, 0.0"
  })
  @DisplayName("a pellet keeps full damage to 4 blocks, a quarter at 8 and nothing at 12")
  void quarterRange(final double travelled, final double share) {
    assertEquals(share, Falloff.share(travelled, 4, 8, 12), 1.0E-9);
  }

  @ParameterizedTest(name = "quarter range {0}")
  @CsvSource({"4", "2", "12", "20"})
  @DisplayName("a quarter range outside the true and spent ranges is ignored")
  void quarterOutside(final double quarter) {
    assertEquals(0.5, Falloff.share(8, 4, quarter, 12), 1.0E-9);
  }

  @ParameterizedTest(name = "{0} of {1}: {2}")
  @CsvSource({"31.9, 32, false", "32, 32, true", "40, 32, true", "0, 2, false"})
  @DisplayName("a round is spent at its spent range")
  void spent(final double travelled, final double spentRange, final boolean spent) {
    assertEquals(spent, Falloff.spent(travelled, spentRange));
  }

  @ParameterizedTest(name = "{0} at speed {1}")
  @CsvSource({"9, 5", "6, 4.9", "2.4, 5", "2.375, 3.2", "0.25, 7.3", "20, 8"})
  @DisplayName("a blow lands with exactly the round's damage, whatever its speed")
  void landed(final double damage, final double speed) {
    final double reached = (float) speed * (double) (float) Falloff.perSpeed(damage, speed);
    assertEquals((float) damage, Falloff.landed(reached, (float) Math.ceil(reached)));
  }

  @ParameterizedTest(name = "{0} dealt as {1}: {2}")
  @CsvSource({
    "3.5714285, 4, 3.571",
    "2.4, 3, 2.4",
    "2.4, 6, 4.8",
    "2.4, 1.5, 1.2",
    "2.4, 0, 0",
    "0.25, 0.5, 0.125",
    "0, 2, 2",
    "6, 6, 6"
  })
  @DisplayName("a blow changed after it is rounded up keeps the same share of its exact damage")
  void landedWithChanges(final double exact, final float dealt, final float landed) {
    assertEquals(landed, Falloff.landed(exact, dealt));
  }

  @ParameterizedTest(name = "{0} at speed {1}: {2}")
  @CsvSource({"0, 5, 0", "-1, 5, 0", "4, 0, 4"})
  @DisplayName("no damage stays none, and a still round keeps its damage")
  void perSpeedEdges(final double damage, final double speed, final double per) {
    assertEquals(per, Falloff.perSpeed(damage, speed), 1.0E-9);
  }
}
