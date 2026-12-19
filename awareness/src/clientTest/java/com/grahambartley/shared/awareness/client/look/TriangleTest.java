package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TriangleTest {

  private static final Triangle RIGHT = new Triangle(0.0F, 0.0F, 0.0F, 3.0F, 4.0F, 3.0F);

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
