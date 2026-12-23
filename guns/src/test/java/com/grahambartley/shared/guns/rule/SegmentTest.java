package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SegmentTest {

  private static final Vec3d TEN = new Vec3d(10.0, 0.0, 0.0);

  @ParameterizedTest(name = "from {0}, {1}: {2}")
  @CsvSource({"5, 3, 5", "0, 2, 0", "-3, 4, 0", "13, 4, 10", "4, 0, 4"})
  @DisplayName("the nearest part of the line to a point is on the line, ends included")
  void nearest(final double x, final double y, final double along) {
    final Vec3d nearest = Segment.nearest(new Vec3d(x, y, 0.0), Vec3d.ZERO, TEN);
    assertEquals(0.0, nearest.distanceTo(new Vec3d(along, 0.0, 0.0)), 1.0E-9);
  }

  @Test
  @DisplayName("the nearest part of a line with no length is where it is")
  void pointLine() {
    assertEquals(TEN, Segment.nearest(new Vec3d(3.0, 4.0, 0.0), TEN, TEN));
  }

  @ParameterizedTest(name = "every {0}: {1} points")
  @CsvSource({"5, 3", "4, 4", "10, 2", "100, 2"})
  @DisplayName("points run from one end to the other, never further apart than the step")
  void points(final double step, final int count) {
    final List<Vec3d> points = Segment.points(Vec3d.ZERO, TEN, step);
    assertEquals(count, points.size());
    assertEquals(Vec3d.ZERO, points.getFirst());
    assertEquals(TEN, points.getLast());
  }

  @ParameterizedTest(name = "from x {0} to x {1} at height {2}: {3} blocks off")
  @CsvSource({"-5, 5, 3, 1", "-5, 5, 1, 0", "-5, -2, 1, 2", "4, 9, 1, 3", "-5, 5, 0, 0"})
  @DisplayName("the nearest part of the line to a body is as close as the line ever gets to it")
  void nearestBody(final double from, final double to, final double height, final double off) {
    final Box body = new Box(0.0, 0.0, 0.0, 1.0, 2.0, 1.0);
    final Vec3d nearest =
        Segment.nearest(body, new Vec3d(from, height, 0.5), new Vec3d(to, height, 0.5));
    assertEquals(off, Math.sqrt(body.squaredMagnitude(nearest)), 1.0E-6);
  }

  @Test
  @DisplayName("a line still closing on a body is nearest at its exact end")
  void closing() {
    final Vec3d end = new Vec3d(-2.0, 1.0, 0.5);
    assertEquals(
        end,
        Segment.nearest(new Box(0.0, 0.0, 0.0, 1.0, 2.0, 1.0), new Vec3d(-9.0, 1.0, 0.5), end));
  }
}
