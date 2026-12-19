package com.grahambartley.shared.controls.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HoldingTagTest {

  private static final HoldingTag GUN = new HoldingTag(FakeSituation.GUNS);

  @Test
  @DisplayName(
      "holds when the situation says an item in its tag is held, in the world or in a screen")
  void holds() {
    assertTrue(GUN.holds(FakeSituation.worldHolding(FakeSituation.GUNS)));
    assertTrue(GUN.holds(FakeSituation.inScreenHolding(Object.class, FakeSituation.GUNS)));
    assertFalse(GUN.holds(FakeSituation.worldHolding(FakeSituation.SWORDS)));
    assertFalse(GUN.holds(FakeSituation.world()));
  }

  @Test
  @DisplayName("two conditions on the same tag are the same condition")
  void sameTag() {
    assertEquals(GUN, new HoldingTag(FakeSituation.GUNS));
    assertTrue(GUN.implies(new HoldingTag(FakeSituation.GUNS)));
    assertNotEquals(GUN, new HoldingTag(FakeSituation.SWORDS));
  }

  @Test
  @DisplayName("excludes nothing")
  void excludes() {
    assertFalse(GUN.excludes(InWorld.INSTANCE));
    assertFalse(GUN.excludes(new ScreenOpen(Object.class)));
    assertFalse(GUN.excludes(new HoldingTag(FakeSituation.SWORDS)));
  }
}
