package com.grahambartley.shared.controls.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.Item;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HoldingItemTest {

  private static final HoldingItem TOOL = new HoldingItem(ToolItem.class);
  private static final HoldingItem SWORD = new HoldingItem(SwordItem.class);

  @Test
  @DisplayName("holds while an item of that class, or of a class that extends it, is held")
  void holds() {
    assertTrue(TOOL.holds(FakeSituation.worldHoldingItem(ToolItem.class)));
    assertTrue(TOOL.holds(FakeSituation.worldHoldingItem(PickaxeItem.class)));
    assertFalse(SWORD.holds(FakeSituation.worldHoldingItem(PickaxeItem.class)));
    assertFalse(SWORD.holds(FakeSituation.worldHoldingItem(Item.class)));
    assertFalse(TOOL.holds(FakeSituation.world()));
  }

  @Test
  @DisplayName("a narrower item class implies a wider one, never the other way")
  void implies() {
    assertTrue(SWORD.implies(TOOL));
    assertTrue(new HoldingItem(PickaxeItem.class).implies(new HoldingItem(MiningToolItem.class)));
    assertTrue(TOOL.implies(new HoldingItem(ToolItem.class)));
    assertFalse(TOOL.implies(SWORD));
    assertFalse(SWORD.implies(InWorld.INSTANCE));
    assertFalse(SWORD.implies(new HoldingTag(FakeSituation.SWORDS)));
  }

  @Test
  @DisplayName("two conditions on the same class are the same condition, and it excludes nothing")
  void sameClass() {
    assertEquals(SWORD, new HoldingItem(SwordItem.class));
    assertFalse(SWORD.excludes(InWorld.INSTANCE));
    assertFalse(SWORD.excludes(new ScreenOpen(Object.class)));
    assertFalse(SWORD.excludes(TOOL));
  }

  @Test
  @DisplayName("a missing item class is refused")
  void refusesNull() {
    assertThrows(NullPointerException.class, () -> new HoldingItem(null));
  }
}
