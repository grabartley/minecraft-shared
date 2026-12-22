package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SwayTest {

  private static final double EXACT = 1.0E-9;

  @ParameterizedTest(name = "zoom {0}: {1}")
  @CsvSource({"1.25, false", "3.9, false", "4, true", "8, true"})
  @DisplayName("only a 4x or 8x scope sways")
  void scoped(final double zoom, final boolean scoped) {
    assertEquals(scoped, Sway.scoped(zoom));
  }

  @Test
  @DisplayName("the sway traces a slow figure of eight that repeats every 4 seconds")
  void loops() {
    assertEquals(new Sway.Offset(0.0, 0.0), Sway.at(0, 1.0));
    assertEquals(1.0, Sway.at(Sway.PERIOD_TICKS / 4, 1.0).yaw(), EXACT);
    assertEquals(0.0, Sway.at(Sway.PERIOD_TICKS / 4, 1.0).pitch(), EXACT);
    assertEquals(0.5, Sway.at(Sway.PERIOD_TICKS / 8, 1.0).pitch(), EXACT);
    assertEquals(Sway.at(7, 1.0), Sway.at(7 + Sway.PERIOD_TICKS, 1.0));
    assertEquals(Sway.at(-3, 1.0), Sway.at(Sway.PERIOD_TICKS - 3, 1.0));
  }

  @Test
  @DisplayName("the steps of one loop add back to where it started and stay small")
  void steps() {
    double yaw = 0.0;
    double pitch = 0.0;
    for (long tick = 1; tick <= Sway.PERIOD_TICKS; tick++) {
      final Sway.Offset step = Sway.step(tick, 0.5);
      assertTrue(Math.abs(step.yaw()) < 0.05 && Math.abs(step.pitch()) < 0.05);
      yaw += step.yaw();
      pitch += step.pitch();
    }
    assertEquals(0.0, yaw, EXACT);
    assertEquals(0.0, pitch, EXACT);
  }

  @Test
  @DisplayName("no amplitude, no sway")
  void still() {
    assertEquals(new Sway.Offset(0.0, 0.0), Sway.step(12, 0.0));
  }
}
