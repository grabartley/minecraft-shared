package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GazeTest {

  private static final double CLOSE = 1.0e-9;

  @ParameterizedTest
  @CsvSource({
    "0, 0, 5, 0",
    "0, -5, 0, 90",
    "0, 5, 0, -90",
    "0, 0, -5, -180",
    "90, -5, 0, 0",
    "90, 0, 5, -90",
    "-90, 5, 0, 0"
  })
  void yawOffIsHowFarRoundThePointIsFromTheFacing(
      final float yaw, final double x, final double z, final double off) {
    final Gaze gaze = new Gaze(Vec3d.ZERO, yaw, 0.0f);
    assertEquals(off, gaze.yawOffTo(new Vec3d(x, 0.0, z)), CLOSE);
  }

  @ParameterizedTest
  @CsvSource({"0, 5", "45, -4"})
  void yawOffOfAPointStraightAboveOrBelowIsZero(final float yaw, final double y) {
    final Gaze gaze = new Gaze(Vec3d.ZERO, yaw, 0.0f);
    assertEquals(0.0, gaze.yawOffTo(new Vec3d(0.0, y, 0.0)), CLOSE);
  }

  @ParameterizedTest
  @CsvSource({"0, 5, 5, -45", "0, -5, 5, 45", "30, -5, 5, 15", "-45, 5, 5, 0"})
  void pitchOffCountsDownAsPositiveLikeTheGame(
      final float pitch, final double y, final double z, final double off) {
    final Gaze gaze = new Gaze(Vec3d.ZERO, 0.0f, pitch);
    assertEquals(off, gaze.pitchOffTo(new Vec3d(0.0, y, z)), CLOSE);
  }

  @Test
  void aPointAtTheEyeIsDeadAhead() {
    final Gaze gaze = new Gaze(new Vec3d(1.0, 2.0, 3.0), 40.0f, 20.0f);
    assertEquals(0.0, gaze.yawOffTo(new Vec3d(1.0, 2.0, 3.0)));
    assertEquals(0.0, gaze.pitchOffTo(new Vec3d(1.0, 2.0, 3.0)));
  }

  @Test
  void aheadIsOneBlockAlongALookYawAtEyeHeight() {
    final Gaze gaze = new Gaze(new Vec3d(10.0, 64.0, 10.0), 0.0f, 0.0f);
    final Vec3d south = gaze.ahead(0.0f);
    assertEquals(10.0, south.x, CLOSE);
    assertEquals(11.0, south.z, CLOSE);
    final Vec3d west = gaze.ahead(90.0f);
    assertEquals(9.0, west.x, CLOSE);
    assertEquals(10.0, west.z, CLOSE);
    assertEquals(64.0, west.y, CLOSE);
  }
}
