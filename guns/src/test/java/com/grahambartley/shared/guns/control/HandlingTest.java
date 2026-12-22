package com.grahambartley.shared.guns.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class HandlingTest {

  private static final Item GUN = TestItems.PISTOL;
  private static final Item OTHER_GUN = TestItems.SUPPRESSOR;
  private static final Item NOT_A_GUN = TestItems.WORN_SUPPRESSOR;
  private static final GunStats STATS =
      GunStats.DEFAULTS.with(GunStat.DRAW_TICKS, 10).with(GunStat.SPRINT_TO_FIRE_TICKS, 4);

  @Test
  @DisplayName("a gun drawn into the main hand fires only once its draw time has passed")
  void drawsMainHand() {
    final Handling handling = new Handling(0, NOT_A_GUN, NOT_A_GUN, false, 0);
    handling.see(0, GUN, NOT_A_GUN, false, 100);
    assertFalse(handling.ready(Hand.MAIN_HAND, 109, STATS));
    assertTrue(handling.ready(Hand.MAIN_HAND, 110, STATS));
  }

  @Test
  @DisplayName("switching to another slot with the same gun draws it again")
  void slotSwitchDraws() {
    final Handling handling = new Handling(0, GUN, NOT_A_GUN, false, 0);
    handling.see(1, GUN, NOT_A_GUN, false, 100);
    assertFalse(handling.ready(Hand.MAIN_HAND, 105, STATS));
  }

  @Test
  @DisplayName("drawing into one hand does not lower the gun already held in the other")
  void handsDrawApart() {
    final Handling handling = new Handling(0, GUN, NOT_A_GUN, false, 0);
    handling.see(0, GUN, OTHER_GUN, false, 100);
    assertTrue(handling.ready(Hand.MAIN_HAND, 101, STATS));
    assertFalse(handling.ready(Hand.OFF_HAND, 101, STATS));
    assertTrue(handling.ready(Hand.OFF_HAND, 110, STATS));
  }

  @Test
  @DisplayName("a gun cannot fire while sprinting or until the sprint to fire time has passed")
  void sprintToFire() {
    final Handling handling = new Handling(0, GUN, NOT_A_GUN, false, 0);
    handling.see(0, GUN, NOT_A_GUN, true, 100);
    assertFalse(handling.sprintReady(102, STATS));
    handling.see(0, GUN, NOT_A_GUN, false, 110);
    assertFalse(handling.ready(Hand.MAIN_HAND, 113, STATS));
    assertTrue(handling.ready(Hand.MAIN_HAND, 114, STATS));
  }

  @Test
  @DisplayName("the sprint recovery runs out on the tick the gun can fire again")
  void sprintRecovery() {
    final Handling handling = new Handling(0, GUN, NOT_A_GUN, false, 0);
    assertEquals(0.0F, handling.sprintRecovery(50, STATS));
    handling.see(0, GUN, NOT_A_GUN, true, 100);
    assertEquals(1.0F, handling.sprintRecovery(105, STATS));
    handling.see(0, GUN, NOT_A_GUN, false, 110);
    assertEquals(0.5F, handling.sprintRecovery(112, STATS));
    assertTrue(handling.sprintRecovery(113, STATS) > 0.0F);
    assertFalse(handling.sprintReady(113, STATS));
    assertEquals(0.0F, handling.sprintRecovery(114, STATS));
    assertTrue(handling.sprintReady(114, STATS));
  }

  @Test
  @DisplayName("a sprint is noticed only when it starts after the given tick")
  void sprintedSince() {
    final Handling handling = new Handling(0, GUN, NOT_A_GUN, false, 0);
    assertFalse(handling.sprintedSince(50));
    handling.see(0, GUN, NOT_A_GUN, true, 60);
    assertTrue(handling.sprintedSince(50));
    assertFalse(handling.sprintedSince(60));
  }

  @Test
  @DisplayName("a holder first seen sprinting counts the sprint as started then")
  void firstSeenSprinting() {
    final Handling handling = new Handling(0, GUN, NOT_A_GUN, true, 40);
    assertTrue(handling.sprintedSince(39));
    assertFalse(handling.sprintReady(41, STATS));
  }

  @Test
  @DisplayName("with no draw or sprint time a gun is ready at once")
  void defaultsReady() {
    final Handling handling = new Handling(0, NOT_A_GUN, NOT_A_GUN, false, 0);
    handling.see(0, GUN, NOT_A_GUN, false, 100);
    assertTrue(handling.ready(Hand.MAIN_HAND, 100, GunStats.DEFAULTS));
  }
}
