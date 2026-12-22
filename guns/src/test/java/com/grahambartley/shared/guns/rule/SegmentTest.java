package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SegmentTest {

  private static final Vec3d TEN = new Vec3d(10.0, 0.0, 0.0);

  @ParameterizedTest(name = "from {0}, {1}: {2}")
  @CsvSource({"5, 3, 3", "0, 2, 2", "-3, 4, 5", "13, 4, 5", "4, 0, 0"})
  @DisplayName("a point is measured to the nearest part of the line, ends included")
  void distance(final double x, final double y, final double away) {
    assertEquals(away, Segment.distance(new Vec3d(x, y, 0.0), Vec3d.ZERO, TEN), 1.0E-9);
  }

  @Test
  @DisplayName("a line with no length is measured as a point")
  void pointLine() {
    assertEquals(5.0, Segment.distance(new Vec3d(3.0, 4.0, 0.0), Vec3d.ZERO, Vec3d.ZERO), 1.0E-9);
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
}
