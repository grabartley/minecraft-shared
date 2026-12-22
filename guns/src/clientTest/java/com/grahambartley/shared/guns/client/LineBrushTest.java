package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LineBrushTest {

  @ParameterizedTest(name = "{0} wide at {1} blocks: {2}")
  @CsvSource({"0.02, 0, 0.02", "0.02, 10, 0.02", "0.02, 100, 0.12"})
  @DisplayName("a far line is drawn wider so it does not vanish")
  void halfWidth(final double width, final double distance, final double half) {
    assertEquals(half, LineBrush.halfWidth(width, distance), 1.0E-9);
  }

  @Test
  @DisplayName("a line's width faces the camera and runs across the line")
  void side() {
    final Vec3d from = new Vec3d(-2.0, 1.0, 5.0);
    final Vec3d to = new Vec3d(3.0, 0.5, 9.0);
    final Vec3d side = LineBrush.side(from, to);
    assertEquals(1.0, side.length(), 1.0E-6);
    assertEquals(0.0, side.dotProduct(from), 1.0E-6);
    assertEquals(0.0, side.dotProduct(to.subtract(from)), 1.0E-6);
  }
}
