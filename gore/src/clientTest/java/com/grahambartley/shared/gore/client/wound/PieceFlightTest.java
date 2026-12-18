package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalDouble;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PieceFlightTest {

  @ParameterizedTest(name = "thrown at {0} up onto a floor at {1}")
  @CsvSource({"0.14, 63.0", "0.0, 63.5", "0.3, 60.0"})
  @DisplayName("a thrown piece arcs, falls, never sinks below the floor and rests lying flat")
  void lands(final double lift, final double floor) {
    PieceFlight flight =
        PieceFlight.thrown(new Vec3d(0.0, 64.0, 0.0), new Vec3d(0.18, lift, 0.0), 20.0F, -10.0F);
    int steps = 0;
    while (!flight.landed() && steps < 200) {
      flight = flight.step(OptionalDouble.of(floor), false, false, false);
      assertTrue(flight.pos().y >= floor, "below the floor at step " + steps);
      steps++;
    }
    assertTrue(flight.landed(), "never landed");
    assertEquals(floor, flight.pos().y, 1.0e-9);
    assertEquals(Vec3d.ZERO, flight.velocity());
    assertEquals(90.0F, Math.abs(flight.pitch()));
    assertTrue(flight.pos().x > 0.0, "it travels the way it was thrown");
    assertEquals(flight, flight.step(OptionalDouble.of(floor), false, false, false));
  }

  @ParameterizedTest(name = "blocked x {0}, z {1}")
  @CsvSource({"true, false", "false, true", "true, true"})
  @DisplayName("a wall stops the piece moving into it but not its fall")
  void walls(final boolean blockedX, final boolean blockedZ) {
    final PieceFlight next =
        PieceFlight.thrown(new Vec3d(0.0, 64.0, 0.0), new Vec3d(0.2, 0.0, 0.2), 0.0F, 0.0F)
            .step(OptionalDouble.empty(), blockedX, false, blockedZ);
    assertEquals(blockedX, next.pos().x == 0.0);
    assertEquals(blockedZ, next.pos().z == 0.0);
    assertTrue(next.pos().y < 64.0);
    assertFalse(next.landed());
  }

  @ParameterizedTest(name = "rising past a floor at {0}")
  @CsvSource({"64.1", "64.05"})
  @DisplayName("a piece still rising does not catch on a floor")
  void rising(final double floor) {
    final PieceFlight next =
        PieceFlight.thrown(new Vec3d(0.0, 64.0, 0.0), new Vec3d(0.0, 0.3, 0.0), 0.0F, 0.0F)
            .step(OptionalDouble.of(floor), false, false, false);
    assertFalse(next.landed());
  }

  @ParameterizedTest(name = "floor dropped from 63 to {0}")
  @CsvSource({"62.0", "''"})
  @DisplayName("a resting piece falls again when the block under it goes")
  void fallsAgain(final String lower) {
    final PieceFlight resting =
        new PieceFlight(new Vec3d(0.0, 63.0, 0.0), Vec3d.ZERO, 90.0F, 0.0F, 0.0F, 0.0F, true);
    final PieceFlight next =
        resting.step(
            lower.isEmpty() ? OptionalDouble.empty() : OptionalDouble.of(Double.parseDouble(lower)),
            false,
            false,
            false);
    assertFalse(next.landed());
    assertTrue(next.pos().y < 63.0);
  }

  @ParameterizedTest(name = "thrown up at {0}")
  @CsvSource({"0.3", "0.1"})
  @DisplayName("a ceiling stops a piece rising")
  void ceiling(final double lift) {
    final PieceFlight next =
        PieceFlight.thrown(new Vec3d(0.0, 64.0, 0.0), new Vec3d(0.0, lift, 0.0), 0.0F, 0.0F)
            .step(OptionalDouble.empty(), false, true, false);
    assertTrue(next.pos().y < 64.0);
  }
}
