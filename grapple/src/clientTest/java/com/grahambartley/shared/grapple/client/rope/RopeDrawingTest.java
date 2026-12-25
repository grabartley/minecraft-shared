package com.grahambartley.shared.grapple.client.rope;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RopeDrawingTest {

  private static final Vec3d FROM = new Vec3d(10.0, 70.0, -4.0);

  @ParameterizedTest
  @CsvSource({"5, 0, 0", "0, 9, 0", "0, -9, 0", "0.01, 9, 0", "3, 4, -12"})
  @DisplayName("both ribbons are one wide and square to the rope and each other")
  void square(final double x, final double y, final double z) {
    final Vec3d along = new Vec3d(x, y, z);
    final RopeDrawing.Strip strip = new RopeDrawing.Strip(FROM, FROM.add(along));
    assertEquals(1.0, strip.across().length(), 1.0e-6);
    assertEquals(1.0, strip.upright().length(), 1.0e-6);
    assertEquals(0.0, strip.across().dotProduct(along), 1.0e-6);
    assertEquals(0.0, strip.upright().dotProduct(along), 1.0e-6);
    assertEquals(0.0, strip.upright().dotProduct(strip.across()), 1.0e-6);
  }

  @ParameterizedTest
  @CsvSource({"0.2, 1", "1.0, 1", "1.1, 2", "24.0, 24"})
  @DisplayName("a rope has a segment for each block of its length, from end to end")
  void segments(final double length, final int segments) {
    final RopeDrawing.Strip strip = new RopeDrawing.Strip(FROM, FROM.add(length, 0.0, 0.0));
    assertEquals(segments, strip.segments());
    assertEquals(FROM, strip.point(0));
    assertEquals(0.0, strip.point(segments).distanceTo(strip.to()), 1.0e-6);
  }

  @Test
  @DisplayName("the texture repeats once a block")
  void texture() {
    final RopeDrawing.Strip strip = new RopeDrawing.Strip(FROM, FROM.add(0.0, 3.5, 0.0));
    assertEquals(0.0F, strip.alongTexture(0));
    assertEquals(3.5F, strip.alongTexture(strip.segments()), 1.0e-6F);
  }
}
