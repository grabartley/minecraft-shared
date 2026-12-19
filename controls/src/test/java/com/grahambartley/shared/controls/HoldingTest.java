package com.grahambartley.shared.controls;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HoldingTest {

  private static final Holding GUN = new Holding(FakeSituation.GUNS);

  @Test
  @DisplayName("holds while an item in the tag is held, in the world or in a screen")
  void holds() {
    assertTrue(GUN.holds(FakeSituation.worldHolding(FakeSituation.GUNS)));
    assertTrue(GUN.holds(FakeSituation.inScreenHolding(Object.class, FakeSituation.GUNS)));
    assertFalse(GUN.holds(FakeSituation.worldHolding(FakeSituation.SWORDS)));
    assertFalse(GUN.holds(FakeSituation.world()));
  }

  @Test
  @DisplayName("two conditions on the same tag are the same condition")
  void sameTag() {
    assertEquals(GUN, Conditions.holding(FakeSituation.GUNS));
    assertTrue(GUN.implies(Conditions.holding(FakeSituation.GUNS)));
    assertNotEquals(GUN, Conditions.holding(FakeSituation.SWORDS));
  }

  @Test
  @DisplayName("excludes nothing")
  void excludes() {
    assertFalse(GUN.excludes(Conditions.inWorld()));
    assertFalse(GUN.excludes(Conditions.screen(Object.class)));
    assertFalse(GUN.excludes(Conditions.holding(FakeSituation.SWORDS)));
  }
}
