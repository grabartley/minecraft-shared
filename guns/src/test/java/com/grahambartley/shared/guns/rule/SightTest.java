package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SightTest {

  @ParameterizedTest(name = "{0} degrees off with a half angle of {1}: {2}")
  @CsvSource({
    "0, 20, true",
    "19, 20, true",
    "21, 20, false",
    "-19, 20, true",
    "89, 90, true",
    "180, 90, false"
  })
  @DisplayName("something is in view when it is within the angle, however far away it is")
  void within(final double degrees, final double halfAngle, final boolean seen) {
    final double radians = Math.toRadians(degrees);
    final Vec3d toward = new Vec3d(Math.sin(radians), 0.0, Math.cos(radians)).multiply(30.0);
    assertEquals(seen, Sight.within(new Vec3d(0.0, 0.0, 1.0), toward, halfAngle));
  }

  @ParameterizedTest(name = "{0} degrees to the side and {1} up: {2}")
  @CsvSource({
    "0, 0, true",
    "79, 0, true",
    "-79, 59, true",
    "81, 0, false",
    "-81, 0, false",
    "0, 59, true",
    "0, 61, false",
    "0, -61, false",
    "180, 0, false"
  })
  @DisplayName("a creature sees 80 degrees to each side and 60 up and down")
  void sees(final double side, final double up, final boolean seen) {
    final Vec3d look = Vec3d.fromPolar(0.0F, 170.0F);
    final Vec3d toward = Vec3d.fromPolar((float) -up, (float) (170.0 + side)).multiply(9.0);
    assertEquals(seen, Sight.sees(look, toward));
  }
}
