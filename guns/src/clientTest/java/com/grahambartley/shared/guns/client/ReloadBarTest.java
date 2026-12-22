package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReloadBarTest {

  private static final float ROUNDING = 1.0E-6F;

  private static void tick(final ReloadBar bar, final int ticks) {
    for (int tick = 0; tick < ticks; tick++) {
      bar.tick();
    }
  }

  @Test
  @DisplayName("each step fills its own share, and the last one ends at full")
  void fills() {
    final ReloadBar bar = new ReloadBar();
    bar.step(2, 10);
    assertEquals(0.0F, bar.share(0.0F), ROUNDING);
    tick(bar, 5);
    assertEquals(0.25F, bar.share(0.0F), ROUNDING);
    assertEquals(0.275F, bar.share(0.5F), ROUNDING);
    tick(bar, 5);
    bar.step(1, 10);
    assertEquals(0.5F, bar.share(0.0F), ROUNDING);
    tick(bar, 10);
    assertEquals(1.0F, bar.share(0.0F), ROUNDING);
  }

  @Test
  @DisplayName("more steps than first said slow the bar and never move it back")
  void neverGoesBack() {
    final ReloadBar bar = new ReloadBar();
    bar.step(2, 10);
    tick(bar, 10);
    bar.step(5, 10);
    assertEquals(0.5F, bar.share(0.0F), ROUNDING);
    tick(bar, 10);
    assertEquals(0.6F, bar.share(0.0F), ROUNDING);
  }

  @Test
  @DisplayName("a late step waits at the end of its share, and a lost end drops the bar")
  void lateAndLost() {
    final ReloadBar bar = new ReloadBar();
    bar.step(1, 10);
    tick(bar, 10 + ReloadBar.GRACE_TICKS);
    assertTrue(bar.active());
    assertEquals(1.0F, bar.share(0.0F), ROUNDING);
    bar.tick();
    assertFalse(bar.active());
  }

  @Test
  @DisplayName("a reload that ended starts the next bar from empty")
  void restarts() {
    final ReloadBar bar = new ReloadBar();
    bar.step(1, 10);
    tick(bar, 10);
    bar.end();
    assertEquals(0.0F, bar.share(0.0F), ROUNDING);
    bar.step(2, 10);
    assertEquals(0.0F, bar.share(0.0F), ROUNDING);
  }
}
