package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TriangleTest {

  private static final Triangle RIGHT = new Triangle(0.0F, 0.0F, 0.0F, 3.0F, 4.0F, 3.0F);
  private static final Triangle MIRRORED = new Triangle(0.0F, 0.0F, 4.0F, 3.0F, 0.0F, 3.0F);

  @ParameterizedTest
  @CsvSource({"1.0, 2.0", "0.0, 0.0", "0.0, 1.5", "2.0, 3.0", "2.0, 1.5"})
  void containsPointsInsideAndOnTheEdges(final float x, final float y) {
    assertTrue(RIGHT.contains(x, y));
    assertTrue(MIRRORED.contains(x, y));
  }

  @ParameterizedTest
  @CsvSource({"-0.1, 1.0", "1.0, 3.1", "3.0, 1.0", "5.0, 3.0", "0.0, -0.1"})
  void leavesOutPointsOutside(final float x, final float y) {
    assertFalse(RIGHT.contains(x, y));
    assertFalse(MIRRORED.contains(x, y));
  }

  @Test
  void insetByNothingKeepsTheTriangle() {
    final Triangle same = RIGHT.inset(0.0F);
    assertEquals(RIGHT.tipX(), same.tipX(), 1.0e-5F);
    assertEquals(RIGHT.rightY(), same.rightY(), 1.0e-5F);
  }

  @Test
  void insetMovesEachEdgeInByTheGivenDistance() {
    final Triangle inner = RIGHT.inset(0.5F);
    assertEquals(0.5F, inner.leftX(), 1.0e-5F);
    assertEquals(2.5F, inner.leftY(), 1.0e-5F);
  }

  @Test
  void insetPastTheMiddleShrinksToAPoint() {
    final Triangle point = RIGHT.inset(10.0F);
    assertEquals(point.tipX(), point.rightX(), 1.0e-5F);
    assertEquals(point.tipY(), point.leftY(), 1.0e-5F);
    assertEquals(1.0F, point.tipX(), 1.0e-5F);
    assertEquals(2.0F, point.tipY(), 1.0e-5F);
  }
}
