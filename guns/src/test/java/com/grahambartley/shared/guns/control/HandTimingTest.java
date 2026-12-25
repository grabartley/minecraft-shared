package com.grahambartley.shared.guns.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class HandTimingTest {

  private static final Item GUN = TestItems.PISTOL;
  private static final Item OTHER_GUN = TestItems.SUPPRESSOR;
  private static final Item NOT_A_GUN = TestItems.WORN_SUPPRESSOR;
  private static final GunStats STATS =
      GunStats.DEFAULTS.with(GunStat.DRAW_TICKS, 10).with(GunStat.SPRINT_TO_FIRE_TICKS, 4);

  @Test
  @DisplayName("a gun drawn into the main hand fires only once its draw time has passed")
  void drawsMainHand() {
    final HandTiming timing = new HandTiming(0, NOT_A_GUN, NOT_A_GUN, false, 0);
    timing.see(0, GUN, NOT_A_GUN, false, 100);
    assertFalse(timing.ready(Hand.MAIN_HAND, 109, STATS));
    assertTrue(timing.ready(Hand.MAIN_HAND, 110, STATS));
  }

  @Test
  @DisplayName("switching to another slot with the same gun draws it again")
  void slotSwitchDraws() {
    final HandTiming timing = new HandTiming(0, GUN, NOT_A_GUN, false, 0);
    timing.see(1, GUN, NOT_A_GUN, false, 100);
    assertFalse(timing.ready(Hand.MAIN_HAND, 105, STATS));
  }

  @Test
  @DisplayName("drawing into one hand does not lower the gun already held in the other")
  void handsDrawApart() {
    final HandTiming timing = new HandTiming(0, GUN, NOT_A_GUN, false, 0);
    timing.see(0, GUN, OTHER_GUN, false, 100);
    assertTrue(timing.ready(Hand.MAIN_HAND, 101, STATS));
    assertFalse(timing.ready(Hand.OFF_HAND, 101, STATS));
    assertTrue(timing.ready(Hand.OFF_HAND, 110, STATS));
  }

  @Test
  @DisplayName("a gun cannot fire while sprinting or until the sprint to fire time has passed")
  void sprintToFire() {
    final HandTiming timing = new HandTiming(0, GUN, NOT_A_GUN, false, 0);
    timing.see(0, GUN, NOT_A_GUN, true, 100);
    assertFalse(timing.sprintReady(102, STATS));
    timing.see(0, GUN, NOT_A_GUN, false, 110);
    assertFalse(timing.ready(Hand.MAIN_HAND, 113, STATS));
    assertTrue(timing.ready(Hand.MAIN_HAND, 114, STATS));
  }

  @Test
  @DisplayName("the sprint recovery runs out on the tick the gun can fire again")
  void sprintRecovery() {
    final HandTiming timing = new HandTiming(0, GUN, NOT_A_GUN, false, 0);
    assertEquals(0.0F, timing.sprintRecovery(50, STATS));
    timing.see(0, GUN, NOT_A_GUN, true, 100);
    assertEquals(1.0F, timing.sprintRecovery(105, STATS));
    timing.see(0, GUN, NOT_A_GUN, false, 110);
    assertEquals(0.5F, timing.sprintRecovery(112, STATS));
    assertTrue(timing.sprintRecovery(113, STATS) > 0.0F);
    assertFalse(timing.sprintReady(113, STATS));
    assertEquals(0.0F, timing.sprintRecovery(114, STATS));
    assertTrue(timing.sprintReady(114, STATS));
  }

  @Test
  @DisplayName("a sprint is noticed only when it starts after the given tick")
  void sprintedSince() {
    final HandTiming timing = new HandTiming(0, GUN, NOT_A_GUN, false, 0);
    assertFalse(timing.sprintedSince(50));
    timing.see(0, GUN, NOT_A_GUN, true, 60);
    assertTrue(timing.sprintedSince(50));
    assertFalse(timing.sprintedSince(60));
  }

  @Test
  @DisplayName("a holder first seen sprinting counts the sprint as started then")
  void firstSeenSprinting() {
    final HandTiming timing = new HandTiming(0, GUN, NOT_A_GUN, true, 40);
    assertTrue(timing.sprintedSince(39));
    assertFalse(timing.sprintReady(41, STATS));
  }

  @Test
  @DisplayName("with no draw or sprint time a gun is ready at once")
  void defaultsReady() {
    final HandTiming timing = new HandTiming(0, NOT_A_GUN, NOT_A_GUN, false, 0);
    timing.see(0, GUN, NOT_A_GUN, false, 100);
    assertTrue(timing.ready(Hand.MAIN_HAND, 100, GunStats.DEFAULTS));
  }

  private static HandTiming sprintEnded(final boolean sprintingAgain, final long endedAt) {
    final HandTiming timing = new HandTiming(0, GUN, NOT_A_GUN, true, endedAt - 1);
    timing.see(0, GUN, NOT_A_GUN, false, endedAt);
    timing.see(0, GUN, NOT_A_GUN, sprintingAgain, endedAt + 1);
    return timing;
  }

  @ParameterizedTest(name = "drawn at {1}, now {0}, draw {2}: {3}")
  @CsvSource({"100, 100, 6, false", "105, 100, 6, false", "106, 100, 6, true", "100, 100, 0, true"})
  @DisplayName("a gun fires only once its draw time has passed since it came to hand")
  void drawn(final long now, final long drawnAt, final int drawTicks, final boolean drawn) {
    final HandTiming timing = new HandTiming(0, GUN, NOT_A_GUN, false, drawnAt);
    final GunStats stats = GunStats.DEFAULTS.with(GunStat.DRAW_TICKS, drawTicks);
    assertEquals(drawn, timing.ready(Hand.MAIN_HAND, now, stats));
  }

  @ParameterizedTest(name = "sprinting {0}, now {1}, ended {2}, delay {3}: {4}")
  @CsvSource({
    "true, 200, 0, 3, false",
    "true, 200, 0, 0, false",
    "false, 100, 100, 3, false",
    "false, 102, 100, 3, false",
    "false, 103, 100, 3, true",
    "false, 100, 100, 0, true"
  })
  @DisplayName("no firing while sprinting, and only after the sprint to fire time once it ends")
  void sprintReady(
      final boolean sprinting,
      final long now,
      final long endedAt,
      final int sprintToFire,
      final boolean ready) {
    final GunStats stats = GunStats.DEFAULTS.with(GunStat.SPRINT_TO_FIRE_TICKS, sprintToFire);
    assertEquals(ready, sprintEnded(sprinting, endedAt).sprintReady(now, stats));
  }

  @ParameterizedTest(name = "sprinting {0}, now {1}, ended {2}, delay {3}: {4}")
  @CsvSource({
    "true, 200, 0, 4, 1.0",
    "false, 100, 100, 4, 1.0",
    "false, 101, 100, 4, 0.75",
    "false, 103, 100, 4, 0.25",
    "false, 104, 100, 4, 0.0",
    "false, 150, 100, 4, 0.0",
    "false, 100, 100, 0, 0.0"
  })
  @DisplayName(
      "the share of the sprint to fire time still to run falls to nothing as the gun is ready")
  void sprintRecoveryShare(
      final boolean sprinting,
      final long now,
      final long endedAt,
      final int sprintToFire,
      final float recovery) {
    final GunStats stats = GunStats.DEFAULTS.with(GunStat.SPRINT_TO_FIRE_TICKS, sprintToFire);
    assertEquals(recovery, sprintEnded(sprinting, endedAt).sprintRecovery(now, stats), 1.0E-6F);
  }

  @Test
  @DisplayName("a holder that never sprinted has nothing to recover from")
  void neverSprinted() {
    final HandTiming timing = new HandTiming(0, GUN, NOT_A_GUN, false, 0);
    assertEquals(0.0F, timing.sprintRecovery(100, STATS));
    assertTrue(timing.sprintReady(100, STATS));
  }

  @ParameterizedTest(name = "pulled {0}, sprint started {1}: {2}")
  @CsvSource({"100, 99, false", "100, 100, false", "100, 101, true"})
  @DisplayName("a waiting pull is dropped by a sprint that started after it")
  void sprintStartedAfterPull(final long pulledAt, final long startedAt, final boolean since) {
    final HandTiming timing = new HandTiming(0, GUN, NOT_A_GUN, true, startedAt);
    assertEquals(since, timing.sprintedSince(pulledAt));
  }
}
