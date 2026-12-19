package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Vector2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WedgeGeometryTest {

  private static final float CX = 200.0F;
  private static final float CY = 120.0F;
  private static final float EPS = 1.0e-3F;

  @ParameterizedTest
  @CsvSource({"0.0, 6.0", "50.0, 12.0", "100.0, 18.0", "150.0, 18.0", "-5.0, 6.0"})
  void growsFromSixToEighteenWithAwareness(final float value, final float length) {
    assertEquals(length, WedgeGeometry.length(value), EPS);
  }

  @ParameterizedTest
  @CsvSource({"0.0, 1.0, 0.0", "-1.0, 0.0, 90.0", "1.0, 0.0, -90.0", "-1.0, 1.0, 45.0"})
  void worldYawMatchesTheGameFacing(final double dx, final double dz, final float yaw) {
    assertEquals(yaw, WedgeGeometry.worldYaw(dx, dz), EPS);
  }

  @Test
  void aWatcherDueNorthIsHalfATurnFromSouth() {
    assertEquals(180.0F, Math.abs(WedgeGeometry.worldYaw(0.0, -1.0)), EPS);
  }

  @ParameterizedTest
  @CsvSource({"90.0, 0.0, 90.0", "90.0, 90.0, 0.0", "-170.0, 170.0, 20.0", "10.0, 350.0, 20.0"})
  void relativeYawIsMeasuredFromTheCamera(
      final float world, final float camera, final float relative) {
    assertEquals(relative, WedgeGeometry.relativeYaw(world, camera), EPS);
  }

  @Test
  void straightAheadPointsToTheTopOfTheScreen() {
    final Triangle wedge = WedgeGeometry.wedge(CX, CY, 0.0F, 12.0F);
    assertEquals(CX, wedge.tipX(), EPS);
    assertEquals(CY - 48.0F, wedge.tipY(), EPS);
    assertEquals(CX - 6.0F, wedge.leftX(), EPS);
    assertEquals(CY - 36.0F, wedge.leftY(), EPS);
    assertEquals(CX + 6.0F, wedge.rightX(), EPS);
    assertEquals(CY - 36.0F, wedge.rightY(), EPS);
  }

  @Test
  void aWatcherToTheRightPointsRight() {
    final Triangle wedge = WedgeGeometry.wedge(CX, CY, 90.0F, 6.0F);
    assertEquals(CX + 42.0F, wedge.tipX(), EPS);
    assertEquals(CY, wedge.tipY(), EPS);
    assertEquals(CX + 36.0F, wedge.leftX(), EPS);
    assertEquals(12.0F, Math.abs(wedge.leftY() - wedge.rightY()), EPS);
  }

  @Test
  void aWatcherBehindPointsDown() {
    final Triangle wedge = WedgeGeometry.wedge(CX, CY, 180.0F, 18.0F);
    assertEquals(CX, wedge.tipX(), EPS);
    assertEquals(CY + 54.0F, wedge.tipY(), EPS);
  }

  @Test
  void theChevronSitsInsideTheWedgeNearItsBase() {
    final Vector2f ahead = WedgeGeometry.chevronCentre(CX, CY, 0.0F, 10.0F);
    assertEquals(CX, ahead.x, EPS);
    assertEquals(CY - 40.0F, ahead.y, EPS);
    final Vector2f left = WedgeGeometry.chevronCentre(CX, CY, -90.0F, 10.0F);
    assertEquals(CX - 40.0F, left.x, EPS);
    assertEquals(CY, left.y, EPS);
  }
}
