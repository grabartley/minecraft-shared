package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SteadinessTest {

  @ParameterizedTest(name = "speed {0}: {1}")
  @CsvSource({"0, false", "0.01, false", "0.02, true", "0.2, true"})
  @DisplayName("the holder is moving once they cover more than a still step in a tick")
  void moving(final double speed, final boolean moving) {
    assertEquals(moving, Steadiness.moving(speed));
  }

  @ParameterizedTest(name = "on ground {0}, hurt {1} ticks ago: {2}")
  @CsvSource({
    "true, 100, false",
    "false, 100, true",
    "true, 5, true",
    "true, 19, true",
    "true, 20, false"
  })
  @DisplayName("jumping or being hit in the last 20 ticks shakes the holder")
  void shaken(final boolean onGround, final int sinceHurt, final boolean shaken) {
    assertEquals(shaken, Steadiness.shaken(onGround, sinceHurt, 20));
  }

  @ParameterizedTest(name = "settled {0} ticks, settle {1}: {2}")
  @CsvSource({"0, 10, 1.0", "5, 10, 0.5", "10, 10, 0.0", "30, 10, 0.0", "1, 0, 0.0", "-3, 10, 1.0"})
  @DisplayName("the shake fades evenly over the settle time")
  void shakenShare(final long settled, final int settle, final double share) {
    assertEquals(share, Steadiness.shakenShare(settled, settle), 1.0E-9);
  }

  @ParameterizedTest(name = "moved share {0}: {1}")
  @CsvSource({"0, 3", "1, 6", "0.5, 4.5", "2, 6", "-1, 3"})
  @DisplayName("from the hip, spread runs from the hip spread to the moving spread")
  void hip(final double movedShare, final double spread) {
    assertEquals(spread, Steadiness.hip(3, 6, movedShare), 1.0E-9);
  }

  @ParameterizedTest(name = "aimed {0}, hip {1}, walking {2}: {3}")
  @CsvSource({
    "1, 3, false, 1",
    "1, 3, true, 2",
    "1, 1.5, true, 1.5",
    "2, 1, true, 2",
    "0, 3, true, 0"
  })
  @DisplayName("walking while aimed doubles the aimed spread, never past the hip spread")
  void walkingAimed(
      final double aimed, final double hip, final boolean walking, final double spread) {
    assertEquals(spread, Steadiness.aimed(aimed, hip, 6, walking, 0), 1.0E-9);
  }

  @ParameterizedTest(name = "shaken share {0}: {1}")
  @CsvSource({"0, 1", "1, 6", "0.5, 3.5"})
  @DisplayName("while aimed, jumping or a fresh hit moves the spread toward the moving spread")
  void shakenAimed(final double shakenShare, final double spread) {
    assertEquals(spread, Steadiness.aimed(1, 3, 6, false, shakenShare), 1.0E-9);
  }

  @ParameterizedTest(name = "aimed share {0}: {1}")
  @CsvSource({"0, 3", "0.25, 2.5", "0.5, 2", "1, 1", "1.5, 1", "-1, 3"})
  @DisplayName("spread moves evenly from hip to aimed as the gun is raised")
  void spread(final double aimShare, final float spread) {
    assertEquals(spread, Steadiness.spread(3, 1, aimShare), 1.0E-6F);
  }
}
