package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AimProgressTest {

  @ParameterizedTest(name = "aim time {0}, zoom {1}: {2} ticks")
  @CsvSource({"4, 1.25, 4", "6, 2, 6", "8, 4, 9", "8, 6, 9", "8, 8, 10", "5, 12, 7", "0, 1.25, 0"})
  @DisplayName("a 4x optic adds one tick to the aim time and an 8x adds two")
  void ticks(final int aimTicks, final double zoom, final int ticks) {
    assertEquals(ticks, AimProgress.ticks(aimTicks, zoom));
  }

  @Test
  @DisplayName("raising takes the aim time, and lowering takes the same time back")
  void raiseAndLower() {
    int raised = 0;
    for (int tick = 1; tick <= 6; tick++) {
      raised = AimProgress.step(raised, true, 6);
      assertEquals(tick / 6.0, AimProgress.share(raised, 6), 1.0E-9);
    }
    raised = AimProgress.step(raised, true, 6);
    assertEquals(1.0, AimProgress.share(raised, 6), 1.0E-9);
    for (int tick = 5; tick >= 0; tick--) {
      raised = AimProgress.step(raised, false, 6);
      assertEquals(tick / 6.0, AimProgress.share(raised, 6), 1.0E-9);
    }
    assertEquals(0, AimProgress.step(raised, false, 6));
  }

  @Test
  @DisplayName("letting go part way lowers from where the gun got to")
  void partWay() {
    int raised = AimProgress.step(AimProgress.step(0, true, 4), true, 4);
    assertEquals(0.5, AimProgress.share(raised, 4), 1.0E-9);
    raised = AimProgress.step(raised, false, 4);
    assertEquals(0.25, AimProgress.share(raised, 4), 1.0E-9);
  }

  @Test
  @DisplayName("an aim time of zero raises and lowers the gun at once")
  void instant() {
    assertEquals(1.0, AimProgress.share(AimProgress.step(0, true, 0), 0), 1.0E-9);
    assertEquals(0.0, AimProgress.share(AimProgress.step(1, false, 0), 0), 1.0E-9);
  }

  @Test
  @DisplayName("a shorter aim time on a new optic never leaves the gun past fully raised")
  void shorterTime() {
    assertEquals(1.0, AimProgress.share(9, 4), 1.0E-9);
    assertEquals(3, AimProgress.step(9, false, 4));
  }

  @ParameterizedTest(name = "zoom {0} at share {1}: {2}")
  @CsvSource({"1.25, 0, 1", "1.25, 1, 1.25", "1.25, 0.5, 1.125", "4, 0.5, 2.5", "4, 2, 4"})
  @DisplayName("the view zooms in evenly as the gun is raised")
  void zoom(final double zoom, final double share, final double shown) {
    assertEquals(shown, AimProgress.zoom(zoom, share), 1.0E-9);
  }
}
