package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ScopeSwayTest {

  private static final double EXACT = 1.0E-9;

  @ParameterizedTest(name = "zoom {0}: {1}")
  @CsvSource({"1.25, false", "3.9, false", "4, true", "8, true"})
  @DisplayName("only a 4x or 8x scope sways")
  void scoped(final double zoom, final boolean scoped) {
    assertEquals(scoped, ScopeSway.scoped(zoom));
  }

  @Test
  @DisplayName("the sway traces a slow figure of eight that repeats every 4 seconds")
  void loops() {
    assertEquals(new ScopeSway.Offset(0.0, 0.0), ScopeSway.at(0, 1.0));
    assertEquals(1.0, ScopeSway.at(ScopeSway.PERIOD_TICKS / 4, 1.0).yaw(), EXACT);
    assertEquals(0.0, ScopeSway.at(ScopeSway.PERIOD_TICKS / 4, 1.0).pitch(), EXACT);
    assertEquals(0.5, ScopeSway.at(ScopeSway.PERIOD_TICKS / 8, 1.0).pitch(), EXACT);
    assertEquals(ScopeSway.at(7, 1.0), ScopeSway.at(7 + ScopeSway.PERIOD_TICKS, 1.0));
    assertEquals(ScopeSway.at(-3, 1.0), ScopeSway.at(ScopeSway.PERIOD_TICKS - 3, 1.0));
  }

  @Test
  @DisplayName("the steps of one loop add back to where it started and stay small")
  void steps() {
    double yaw = 0.0;
    double pitch = 0.0;
    for (long tick = 1; tick <= ScopeSway.PERIOD_TICKS; tick++) {
      final ScopeSway.Offset step = ScopeSway.step(tick, 0.5);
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
    assertEquals(new ScopeSway.Offset(0.0, 0.0), ScopeSway.step(12, 0.0));
  }
}
