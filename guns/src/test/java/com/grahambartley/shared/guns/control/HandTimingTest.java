package com.grahambartley.shared.guns.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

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
}
