package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EasedValueTest {

  @Test
  void startsAtItsFirstValue() {
    assertEquals(10.0F, EasedValue.of(10.0F).at(0.0F));
  }

  @Test
  void reachesANewTargetOverFourTicks() {
    final EasedValue value = EasedValue.of(6.0F);
    value.aim(18.0F, 10.0F);
    assertEquals(6.0F, value.at(10.0F), 1.0e-5F);
    final float halfWay = value.at(12.0F);
    assertTrue(halfWay > 12.0F && halfWay < 18.0F);
    assertEquals(18.0F, value.at(14.0F), 1.0e-5F);
    assertEquals(18.0F, value.at(40.0F), 1.0e-5F);
  }

  @Test
  void aNewTargetMidWayStartsFromWhereItIs() {
    final EasedValue value = EasedValue.of(0.0F);
    value.aim(100.0F, 0.0F);
    final float midWay = value.at(2.0F);
    value.aim(0.0F, 2.0F);
    assertEquals(midWay, value.at(2.0F), 1.0e-4F);
    assertEquals(0.0F, value.at(6.0F), 1.0e-4F);
  }

  @Test
  void aimingAtTheSameTargetDoesNotRestartTheEase() {
    final EasedValue value = EasedValue.of(0.0F);
    value.aim(100.0F, 0.0F);
    value.aim(100.0F, 3.0F);
    assertEquals(100.0F, value.at(4.0F), 1.0e-4F);
  }

  @Test
  void anAngleTurnsTheShortWayRound() {
    final EasedValue yaw = EasedValue.angle(170.0F);
    yaw.aim(-170.0F, 0.0F);
    final float midWay = yaw.at(2.0F);
    assertTrue(midWay > 170.0F && midWay < 190.0F);
    assertEquals(190.0F, yaw.at(4.0F), 1.0e-4F);
  }

  @Test
  void aimingAnAngleAtTheSameTargetAgainKeepsTheEaseGoing() {
    final EasedValue yaw = EasedValue.angle(170.0F);
    yaw.aim(-170.0F, 0.0F);
    yaw.aim(-170.0F, 1.0F);
    yaw.aim(190.0F, 2.0F);
    assertEquals(190.0F, yaw.at(4.0F), 1.0e-4F);
  }

  @ParameterizedTest
  @CsvSource({
    "0.0, 0.0",
    "179.0, 179.0",
    "180.0, -180.0",
    "190.0, -170.0",
    "-190.0, 170.0",
    "540.0, -180.0",
    "-720.0, 0.0"
  })
  void wrapsIntoOneTurn(final float degrees, final float wrapped) {
    assertEquals(wrapped, EasedValue.wrap(degrees), 1.0e-4F);
  }

  @ParameterizedTest
  @CsvSource({"-1.0, 0.0", "0.0, 0.0", "0.5, 0.875", "1.0, 1.0", "3.0, 1.0"})
  void easesOutAndStaysInRange(final float progress, final float eased) {
    assertEquals(eased, EasedValue.easeOut(progress), 1.0e-6F);
  }

  @Test
  void movesFastestAtTheStart() {
    final float first = EasedValue.easeOut(0.25F) - EasedValue.easeOut(0.0F);
    final float last = EasedValue.easeOut(1.0F) - EasedValue.easeOut(0.75F);
    assertTrue(first > last);
  }
}
