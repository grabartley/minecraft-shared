package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MuzzleTest {

  @ParameterizedTest(name = "{3}, pitch {0}, yaw {1}, right arm {2}, aimed {4}: {5}, {6}, {7}")
  @CsvSource({
    "0, 0, true, UPRIGHT, 0, -0.35, -0.35, 1.1",
    "0, 0, false, UPRIGHT, 0, 0.35, -0.35, 1.1",
    "0, 90, true, UPRIGHT, 0, -1.1, -0.35, -0.35",
    "0, 180, true, UPRIGHT, 0, 0.35, -0.35, -1.1",
    "0, -90, false, UPRIGHT, 0, 1.1, -0.35, -0.35",
    "90, 0, true, UPRIGHT, 0, -0.35, -1.45, 0",
    "0, 0, true, UPRIGHT, 0.5, -0.175, -0.25, 1.1",
    "0, 0, false, UPRIGHT, 1, 0, -0.15, 1.1",
    "0, 90, true, UPRIGHT, 1, -1.1, -0.15, 0",
    "0, 0, true, CRAWLING, 0, -0.35, 0.2, 1.1",
    "0, -90, false, CRAWLING, 0, 1.1, 0.2, -0.35",
    "90, 0, true, CRAWLING, 0, -0.35, -0.9, 0",
    "0, 0, true, SWIMMING, 0, -0.35, 0.2, 1.1",
    "90, 0, true, SWIMMING, 0, -0.35, -1.5, 0.6",
    "-90, 0, true, SWIMMING, 0, -0.35, 0.7, -0.6",
    "90, 90, true, SWIMMING, 0, -0.6, -1.5, -0.35"
  })
  @DisplayName(
      "the muzzle sits ahead of the shooter and out to the side of the gun hand, below the eyes"
          + " of one who stands, above the eyes of one who crawls, tilts with a swimmer and moves to"
          + " the middle and up with an aimed gun")
  void offset(
      final float pitch,
      final float yaw,
      final boolean rightArm,
      final Muzzle.Stance stance,
      final double aimed,
      final double x,
      final double y,
      final double z) {
    final Vec3d muzzle = Muzzle.offset(pitch, yaw, rightArm, stance, aimed);
    assertEquals(x, muzzle.x, 1.0E-4);
    assertEquals(y, muzzle.y, 1.0E-4);
    assertEquals(z, muzzle.z, 1.0E-4);
  }

  @ParameterizedTest(name = "{0} blocks away: {1} of the way to the muzzle")
  @CsvSource({"0, 0", "1.1, 0.5", "2.2, 1", "30, 1"})
  @DisplayName("a line starts nearer the eyes when it ends close by, so it never runs backwards")
  void towards(final double away, final double share) {
    final Vec3d eye = new Vec3d(1.0, 2.0, 3.0);
    final Vec3d muzzle = new Vec3d(1.4, 1.6, 4.0);
    final Vec3d start = Muzzle.towards(eye, muzzle, eye.add(0.0, 0.0, away));
    assertEquals(0.0, start.distanceTo(eye.lerp(muzzle, share)), 1.0E-9);
  }

  @ParameterizedTest(name = "main arm {0}, {1}: right arm {2}")
  @CsvSource({
    "RIGHT, MAIN_HAND, true",
    "RIGHT, OFF_HAND, false",
    "LEFT, MAIN_HAND, false",
    "LEFT, OFF_HAND, true"
  })
  @DisplayName("the gun sits in the right arm when that is the hand holding it")
  void rightArm(final Arm mainArm, final Hand hand, final boolean right) {
    assertEquals(right, Muzzle.rightArm(mainArm, hand));
  }

  @ParameterizedTest(name = "yaw {0}: {1}, {2}")
  @CsvSource({"0, -1, 0", "90, 0, -1", "180, 1, 0", "-90, 0, 1"})
  @DisplayName("right is a quarter turn clockwise from where the holder faces")
  void right(final float yaw, final double x, final double z) {
    assertEquals(0.0, Muzzle.right(yaw).distanceTo(new Vec3d(x, 0.0, z)), 1.0E-4);
  }
}
