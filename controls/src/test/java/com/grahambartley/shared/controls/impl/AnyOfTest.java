package com.grahambartley.shared.controls.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.Condition;
import java.util.Set;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AnyOfTest {

  private static final Condition GUN = new HoldingTag(FakeSituation.GUNS);
  private static final Condition SWORD = new HoldingItem(SwordItem.class);
  private static final Condition TOOL = new HoldingItem(ToolItem.class);
  private static final AnyOf GUN_OR_SWORD = new AnyOf(Set.of(GUN, SWORD));

  @Test
  @DisplayName("holds when any part holds")
  void holds() {
    assertTrue(GUN_OR_SWORD.holds(FakeSituation.worldHolding(FakeSituation.GUNS)));
    assertTrue(GUN_OR_SWORD.holds(FakeSituation.worldHoldingItem(SwordItem.class)));
    assertFalse(GUN_OR_SWORD.holds(FakeSituation.world()));
  }

  @Test
  @DisplayName("implies only what every part implies")
  void implies() {
    assertTrue(new AnyOf(Set.of(SWORD, TOOL)).implies(TOOL));
    assertFalse(new AnyOf(Set.of(SWORD, TOOL)).implies(SWORD));
    assertFalse(GUN_OR_SWORD.implies(GUN));
    assertTrue(GUN_OR_SWORD.implies(new AnyOf(Set.of(GUN, TOOL))));
    assertFalse(new AnyOf(Set.of(GUN, TOOL)).implies(GUN_OR_SWORD));
  }

  @Test
  @DisplayName("excludes only what every part excludes")
  void excludes() {
    final Condition number = new ScreenOpen(Number.class);
    final Condition text = new ScreenOpen(CharSequence.class);
    assertTrue(new AnyOf(Set.of(number, text)).excludes(InWorld.INSTANCE));
    assertTrue(new AnyOf(Set.of(number, InWorld.INSTANCE)).excludes(text));
    assertFalse(
        new AnyOf(Set.of(number, InWorld.INSTANCE)).excludes(new ScreenOpen(Integer.class)));
    assertFalse(new AnyOf(Set.of(number, InWorld.INSTANCE)).excludes(InWorld.INSTANCE));
  }

  @Test
  @DisplayName("the order of the parts does not matter")
  void order() {
    assertEquals(new AnyOf(Set.of(SWORD, GUN)), GUN_OR_SWORD);
  }

  @Test
  @DisplayName("no parts is refused")
  void refusesNone() {
    assertThrows(IllegalArgumentException.class, () -> new AnyOf(Set.of()));
  }
}
