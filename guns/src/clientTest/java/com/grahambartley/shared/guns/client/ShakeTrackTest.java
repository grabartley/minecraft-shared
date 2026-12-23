package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.rule.Shake;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShakeTrackTest {

  private static ShakeTrack shaking(final float degrees, final int ticks) {
    final ShakeTrack track = new ShakeTrack();
    track.add(new Shake(degrees, ticks));
    return track;
  }

  @ParameterizedTest(name = "after {0} ticks: {1} degrees")
  @CsvSource({"0, 2", "5, 1", "9, 0.2", "10, 0", "30, 0"})
  @DisplayName("a shake dies away evenly over its ticks")
  void fades(final int ticks, final double degrees) {
    final ShakeTrack track = shaking(2.0F, 10);
    for (int tick = 0; tick < ticks; tick++) {
      track.tick();
    }
    assertEquals(degrees, track.strength(0.0F), 1.0E-6);
  }

  @Test
  @DisplayName("shakes add up, but never past 3 degrees")
  void adds() {
    final ShakeTrack track = shaking(1.0F, 10);
    track.add(new Shake(1.5F, 10));
    assertEquals(2.5, track.strength(0.0F), 1.0E-6);
    track.add(new Shake(2.0F, 10));
    assertEquals(3.0, track.strength(0.0F), 1.0E-6);
  }

  @Test
  @DisplayName("the camera setting scales the turn, and 0 holds the camera still")
  void scale() {
    final ShakeTrack track = shaking(2.0F, 10);
    final ShakeTrack.Turn full = track.turn(0.5F, 1.0);
    final ShakeTrack.Turn half = track.turn(0.5F, 0.5);
    assertTrue(Math.abs(full.pitch()) > 0.1F && Math.abs(full.pitch()) <= 2.0F);
    assertEquals(full.pitch() / 2.0F, half.pitch(), 1.0E-6F);
    assertEquals(full.roll() / 2.0F, half.roll(), 1.0E-6F);
    assertEquals(ShakeTrack.Turn.NONE, track.turn(0.5F, 0.0));
  }

  @Test
  @DisplayName("a reset stops every shake at once")
  void reset() {
    final ShakeTrack track = shaking(2.0F, 10);
    track.reset();
    assertEquals(ShakeTrack.Turn.NONE, track.turn(0.0F, 1.0));
  }
}
