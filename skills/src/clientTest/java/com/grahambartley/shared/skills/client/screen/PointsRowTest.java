package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PointsRowTest {

  private static final PointsRow ROW = PointsRow.centred(200, 30, 6, 100);

  @Test
  @DisplayName("The row is centred and its bar is as wide as the text above it")
  void centred() {
    assertEquals(200, ROW.left() + ROW.width() / 2);
    assertEquals(100, ROW.detailWidth());
    assertEquals(PointsRow.LEAST_BAR, PointsRow.centred(200, 30, 6, 20).detailWidth());
  }

  @Test
  @DisplayName("The bar fills in step with the experience and never past its ends")
  void filled() {
    assertEquals(0, ROW.filled(0, 100));
    assertEquals(48, ROW.filled(50, 100));
    assertEquals(96, ROW.filled(100, 100));
    assertEquals(96, ROW.filled(250, 100));
  }

  @Test
  @DisplayName("The count and the bar are told apart under the pointer")
  void pointed() {
    assertTrue(ROW.overCount(ROW.left(), 30));
    assertFalse(ROW.overCount(ROW.detailX(), 30));
    assertTrue(ROW.overBar(ROW.detailX(), ROW.barTop()));
    assertFalse(ROW.overBar(ROW.detailX(), ROW.barTop() - 1));
    assertFalse(ROW.overBar(ROW.left(), ROW.barTop()));
  }
}
