package com.grahambartley.shared.awareness.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.api.AwarenessState;
import com.grahambartley.shared.awareness.api.FallRule;
import com.grahambartley.shared.awareness.api.LastSighting;
import java.util.Set;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AwarenessLevelTest {

  private static final FallRule FALL = FallRule.of(40, 10.0);

  @Test
  void startsCalmAtZero() {
    final AwarenessLevel level = new AwarenessLevel();
    assertEquals(0.0, level.value());
    assertEquals(AwarenessState.CALM, level.state(0, FALL));
  }

  @Test
  void risingIsSuspicious() {
    final AwarenessLevel level = new AwarenessLevel();
    level.add(30.0, 100);
    assertEquals(AwarenessState.SUSPICIOUS, level.state(100, FALL));
  }

  @Test
  void staysSuspiciousThroughTheQuietTime() {
    final AwarenessLevel level = new AwarenessLevel();
    level.add(30.0, 100);
    for (long tick = 101; tick < 140; tick++) {
      level.tick(tick, FALL);
    }
    assertEquals(30.0, level.value());
    assertEquals(AwarenessState.SUSPICIOUS, level.state(139, FALL));
  }

  @Test
  void fallsByTenASecondOnceQuietForTwoSeconds() {
    final AwarenessLevel level = new AwarenessLevel();
    level.add(30.0, 100);
    assertEquals(AwarenessState.SEARCHING, level.state(140, FALL));
    for (long tick = 140; tick < 160; tick++) {
      level.tick(tick, FALL);
    }
    assertEquals(20.0, level.value(), 1.0e-9);
    assertEquals(AwarenessState.SEARCHING, level.state(160, FALL));
  }

  @Test
  void fallsToZeroAndTurnsCalm() {
    final AwarenessLevel level = new AwarenessLevel();
    level.add(5.0, 0);
    for (long tick = 0; tick < 200; tick++) {
      level.tick(tick, FALL);
    }
    assertEquals(0.0, level.value());
    assertTrue(level.calm());
    assertEquals(AwarenessState.CALM, level.state(200, FALL));
  }

  @Test
  void aNewNoticeStopsTheFallAndTurnsItSuspiciousAgain() {
    final AwarenessLevel level = new AwarenessLevel();
    level.add(30.0, 0);
    for (long tick = 40; tick < 60; tick++) {
      level.tick(tick, FALL);
    }
    level.add(1.0, 60);
    level.tick(61, FALL);
    assertEquals(21.0, level.value(), 1.0e-9);
    assertEquals(AwarenessState.SUSPICIOUS, level.state(61, FALL));
  }

  @Test
  void loweringTheValueDoesNotRestartTheQuietTime() {
    final AwarenessLevel level = new AwarenessLevel();
    level.add(60.0, 100);
    level.set(40.0, 130);
    assertTrue(level.falling(140, FALL));
    assertEquals(AwarenessState.SEARCHING, level.state(140, FALL));
  }

  @Test
  void settingTheSameValueAgainRestartsTheQuietTime() {
    final AwarenessLevel level = new AwarenessLevel();
    level.set(40.0, 100);
    level.set(40.0, 130);
    assertFalse(level.falling(140, FALL));
    assertTrue(level.falling(170, FALL));
  }

  @Test
  void reachingOneHundredIsAlerted() {
    final AwarenessLevel level = new AwarenessLevel();
    level.add(150.0, 0);
    assertEquals(100.0, level.value());
    assertEquals(AwarenessState.ALERTED, level.state(0, FALL));
  }

  @Test
  void aHoldKeepsItAtOneHundredForItsTimeThenTheQuietTimeStillApplies() {
    final AwarenessLevel level = new AwarenessLevel();
    level.hold(200, 0);
    for (long tick = 1; tick < 200; tick++) {
      level.tick(tick, FALL);
    }
    assertEquals(100.0, level.value());
    assertTrue(level.held(199));
    assertFalse(level.held(200));
    level.tick(200, FALL);
    assertEquals(99.5, level.value(), 1.0e-9);
    assertEquals(AwarenessState.SEARCHING, level.state(201, FALL));
  }

  @Test
  void aHoldDoesNotShortenALongerHold() {
    final AwarenessLevel level = new AwarenessLevel();
    level.hold(200, 0);
    level.hold(10, 5);
    assertTrue(level.held(150));
  }

  @Test
  void aHoldUntilReleasedOutlastsAnyTime() {
    final AwarenessLevel level = new AwarenessLevel();
    level.holdUntilReleased(0);
    for (long tick = 1; tick < 10_000; tick += 37) {
      level.tick(tick, FALL);
    }
    assertEquals(100.0, level.value());
    assertTrue(level.held(Long.MAX_VALUE - 1));
  }

  @Test
  void releaseEndsTheHoldAndTheFallStartsAfterTheQuietTime() {
    final AwarenessLevel level = new AwarenessLevel();
    level.holdUntilReleased(0);
    level.release();
    level.tick(39, FALL);
    assertEquals(100.0, level.value());
    level.tick(40, FALL);
    assertEquals(99.5, level.value(), 1.0e-9);
  }

  @Test
  void aHoldNearTheEndOfTimeDoesNotOverflow() {
    final AwarenessLevel level = new AwarenessLevel();
    level.hold(Long.MAX_VALUE - 5, 100);
    assertTrue(level.held(Long.MAX_VALUE - 1));
  }

  @ParameterizedTest
  @ValueSource(doubles = {0.0, 20.0, 99.9})
  void settingBelowFullEndsAnyHold(final double value) {
    final AwarenessLevel level = new AwarenessLevel();
    level.holdUntilReleased(0);
    level.set(value, 1);
    assertFalse(level.held(2));
    assertEquals(value, level.value());
  }

  @Test
  void settingFullKeepsTheHold() {
    final AwarenessLevel level = new AwarenessLevel();
    level.hold(50, 0);
    level.set(100.0, 10);
    assertTrue(level.held(49));
  }

  @Test
  void setClampsToTheRange() {
    final AwarenessLevel level = new AwarenessLevel();
    level.set(-5.0, 0);
    assertEquals(0.0, level.value());
    level.set(250.0, 0);
    assertEquals(100.0, level.value());
  }

  @Test
  void addReportsEveryCrossing() {
    final AwarenessLevel level = new AwarenessLevel();
    assertEquals(
        Set.of(Crossing.NOTICED, Crossing.HALF_WAY, Crossing.ALERTED), level.add(100.0, 0));
    assertEquals(Set.of(), level.add(5.0, 1));
  }

  @ParameterizedTest
  @ValueSource(doubles = {-1.0, Double.NaN, Double.POSITIVE_INFINITY})
  void addRefusesAmountsBelowZeroOrNotFinite(final double amount) {
    assertThrows(IllegalArgumentException.class, () -> new AwarenessLevel().add(amount, 0));
  }

  @Test
  void setRefusesAValueThatIsNotFinite() {
    assertThrows(IllegalArgumentException.class, () -> new AwarenessLevel().set(Double.NaN, 0));
  }

  @Test
  void holdRefusesANegativeTime() {
    assertThrows(IllegalArgumentException.class, () -> new AwarenessLevel().hold(-1, 0));
  }

  @Test
  void keepsItsCrossingsUntilTheyAreTaken() {
    final AwarenessLevel level = new AwarenessLevel();
    level.add(10.0, 0);
    level.add(90.0, 1);
    assertEquals(
        Set.of(Crossing.NOTICED, Crossing.HALF_WAY, Crossing.ALERTED), level.takeCrossings());
    assertEquals(Set.of(), level.takeCrossings());
  }

  @Test
  void aCrossingAfterATakeIsKeptAgain() {
    final AwarenessLevel level = new AwarenessLevel();
    level.add(10.0, 0);
    level.takeCrossings();
    level.add(40.0, 1);
    assertEquals(Set.of(Crossing.HALF_WAY), level.takeCrossings());
  }

  @Test
  void aSightingRecordsWhereWhenAndTheValueThen() {
    final AwarenessLevel level = new AwarenessLevel();
    assertTrue(level.lastSighting().isEmpty());
    level.add(55.0, 3);
    level.saw(new Vec3d(4.0, 5.0, 6.0), 9);
    assertEquals(
        new LastSighting(new Vec3d(4.0, 5.0, 6.0), 9, 55.0), level.lastSighting().orElseThrow());
  }
}
