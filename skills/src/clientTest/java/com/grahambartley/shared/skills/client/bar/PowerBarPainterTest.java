package com.grahambartley.shared.skills.client.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.grahambartley.shared.skills.power.Cooldown;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerBarPainterTest {

  private static final Cooldown FIVE_SECONDS = new Cooldown(200, 100);

  @Test
  @DisplayName("a cooldown just started covers the whole icon and shows every second")
  void covered() {
    assertEquals(
        new PowerBarPainter.SlotSweep(16, 5), PowerBarPainter.SlotSweep.of(FIVE_SECONDS, 100));
  }

  @Test
  @DisplayName("half way through, the lower half is covered and part seconds count up")
  void half() {
    final PowerBarPainter.SlotSweep sweep = PowerBarPainter.SlotSweep.of(FIVE_SECONDS, 150);
    assertEquals(new PowerBarPainter.SlotSweep(8, 3), sweep);
    assertEquals(8, sweep.top());
  }

  @Test
  @DisplayName("the last tick still shows, and the tick after it is ready")
  void lastTick() {
    final PowerBarPainter.SlotSweep last = PowerBarPainter.SlotSweep.of(FIVE_SECONDS, 199);
    assertEquals(new PowerBarPainter.SlotSweep(1, 1), last);
    assertFalse(last.ready());
    assertEquals(PowerBarPainter.SlotSweep.READY, PowerBarPainter.SlotSweep.of(FIVE_SECONDS, 200));
  }
}
