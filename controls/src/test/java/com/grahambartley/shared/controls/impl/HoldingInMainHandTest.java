package com.grahambartley.shared.controls.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HoldingInMainHandTest {

  private static final HoldingInMainHand TOOL = new HoldingInMainHand(ToolItem.class);
  private static final HoldingInMainHand SWORD = new HoldingInMainHand(SwordItem.class);

  @Test
  @DisplayName("holds only when the situation says the item is in the main hand")
  void holds() {
    assertTrue(TOOL.holds(FakeSituation.worldHoldingInMainHand(ToolItem.class)));
    assertFalse(TOOL.holds(FakeSituation.worldHoldingItem(ToolItem.class)));
    assertFalse(TOOL.holds(FakeSituation.world()));
  }

  @Test
  @DisplayName("implies the same or a wider class in the main hand or in either hand")
  void implies() {
    assertTrue(SWORD.implies(TOOL));
    assertTrue(SWORD.implies(new HoldingInMainHand(SwordItem.class)));
    assertTrue(SWORD.implies(new HoldingItem(SwordItem.class)));
    assertTrue(SWORD.implies(new HoldingItem(ToolItem.class)));
    assertFalse(TOOL.implies(SWORD));
    assertFalse(TOOL.implies(new HoldingItem(SwordItem.class)));
    assertFalse(SWORD.implies(InWorld.INSTANCE));
  }

  @Test
  @DisplayName("either hand never implies the main hand, so a main hand binding is more specific")
  void eitherHandIsWider() {
    assertFalse(new HoldingItem(SwordItem.class).implies(SWORD));
    assertTrue(
        Specificity.moreSpecific(
            Set.of(InWorld.INSTANCE, SWORD),
            Set.of(InWorld.INSTANCE, new HoldingItem(SwordItem.class))));
  }

  @Test
  @DisplayName("two conditions on the same class are the same condition")
  void sameClass() {
    assertEquals(SWORD, new HoldingInMainHand(SwordItem.class));
    assertFalse(SWORD.excludes(TOOL));
  }

  @Test
  @DisplayName("a missing item class is refused")
  void refusesNull() {
    assertThrows(NullPointerException.class, () -> new HoldingInMainHand(null));
  }
}
