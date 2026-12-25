package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.rule.RecoilKick;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RecoilSettleTest {

  private static final float EXACT = 1.0E-5F;

  @Test
  @DisplayName("nothing kicked leaves the view alone")
  void still() {
    assertEquals(0.0F, new RecoilSettle().pitchChange(), EXACT);
  }

  @ParameterizedTest(name = "{0} degrees over {1} ticks")
  @CsvSource({"6, 6", "6, 4", "3, 1", "5, 0"})
  @DisplayName("a kick lifts the view at once, then settles all the way back in even steps")
  void kicksThenSettles(final float degrees, final int settleTicks) {
    final RecoilSettle settle = new RecoilSettle();
    settle.kick(new RecoilKick(degrees, 0.0F), settleTicks);
    assertEquals(-degrees, settle.pitchChange(), EXACT);
    final float step = settleTicks > 0 ? degrees / settleTicks : degrees;
    float back = 0.0F;
    for (int tick = 0; tick < Math.max(1, settleTicks); tick++) {
      assertEquals(step, settle.pitchChange(), EXACT);
      back += step;
    }
    assertEquals(degrees, back, EXACT);
    assertEquals(0.0F, settle.pitchChange(), EXACT);
  }

  @Test
  @DisplayName("a second kick before the view settles adds to what is still owed")
  void kicksAddUp() {
    final RecoilSettle settle = new RecoilSettle();
    settle.kick(new RecoilKick(6.0F, 0.0F), 6);
    settle.pitchChange();
    settle.pitchChange();
    settle.kick(new RecoilKick(6.0F, 0.0F), 6);
    assertEquals(-6.0F, settle.pitchChange(), EXACT);
    float back = 0.0F;
    for (int tick = 0; tick < 6; tick++) {
      back += settle.pitchChange();
    }
    assertEquals(11.0F, back, EXACT);
    assertEquals(0.0F, settle.pitchChange(), EXACT);
  }

  @Test
  @DisplayName("a sideways kick turns the view at once, then settles back the other way")
  void sideways() {
    final RecoilSettle settle = new RecoilSettle();
    settle.kick(new RecoilKick(4.0F, -1.0F), 2);
    assertEquals(-4.0F, settle.pitchChange(), EXACT);
    assertEquals(-1.0F, settle.yawChange(), EXACT);
    assertEquals(0.5F, settle.yawChange(), EXACT);
    assertEquals(0.5F, settle.yawChange(), EXACT);
    assertEquals(0.0F, settle.yawChange(), EXACT);
    assertEquals(2.0F, settle.pitchChange(), EXACT);
    assertEquals(2.0F, settle.pitchChange(), EXACT);
    assertEquals(0.0F, settle.pitchChange(), EXACT);
  }

  @Test
  @DisplayName("a reset forgets every kick")
  void resets() {
    final RecoilSettle settle = new RecoilSettle();
    settle.kick(new RecoilKick(6.0F, 0.0F), 6);
    settle.reset();
    assertEquals(0.0F, settle.pitchChange(), EXACT);
    assertEquals(0.0F, settle.yawChange(), EXACT);
  }
}
