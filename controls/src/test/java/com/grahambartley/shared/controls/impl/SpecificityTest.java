package com.grahambartley.shared.controls.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.Condition;
import java.util.Set;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SpecificityTest {

  private static final Set<Condition> NONE = Set.of();
  private static final Set<Condition> WORLD = Set.of(InWorld.INSTANCE);
  private static final Set<Condition> WORLD_GUN =
      Set.of(InWorld.INSTANCE, new HoldingTag(FakeSituation.GUNS));
  private static final Set<Condition> WORLD_SWORD =
      Set.of(InWorld.INSTANCE, new HoldingTag(FakeSituation.SWORDS));
  private static final Set<Condition> NUMBER_SCREEN = Set.of(new ScreenOpen(Number.class));
  private static final Set<Condition> INTEGER_SCREEN = Set.of(new ScreenOpen(Integer.class));
  private static final Set<Condition> TEXT_SCREEN = Set.of(new ScreenOpen(CharSequence.class));

  @Test
  @DisplayName("more conditions that include all of the other's are more specific")
  void moreSpecific() {
    assertTrue(Specificity.moreSpecific(WORLD_GUN, WORLD));
    assertTrue(Specificity.moreSpecific(WORLD, NONE));
    assertTrue(Specificity.moreSpecific(NUMBER_SCREEN, NONE));
    assertFalse(Specificity.moreSpecific(WORLD, WORLD_GUN));
    assertFalse(Specificity.moreSpecific(WORLD, WORLD));
    assertFalse(Specificity.moreSpecific(WORLD_GUN, WORLD_SWORD));
  }

  @Test
  @DisplayName("a narrower screen is more specific than a wider one")
  void narrowerScreen() {
    assertTrue(Specificity.moreSpecific(INTEGER_SCREEN, NUMBER_SCREEN));
    assertFalse(Specificity.moreSpecific(NUMBER_SCREEN, INTEGER_SCREEN));
  }

  @Test
  @DisplayName("a narrower held item class is more specific than a wider one")
  void narrowerItem() {
    final Set<Condition> worldTool = Set.of(InWorld.INSTANCE, new HoldingItem(ToolItem.class));
    final Set<Condition> worldSword = Set.of(InWorld.INSTANCE, new HoldingItem(SwordItem.class));
    assertTrue(Specificity.moreSpecific(worldSword, worldTool));
    assertTrue(Specificity.moreSpecific(worldTool, WORLD));
    assertFalse(Specificity.moreSpecific(worldTool, worldSword));
    assertFalse(Specificity.tie(worldSword, worldTool));
  }

  @Test
  @DisplayName("one part, or a narrower one, is more specific than any of several")
  void anyOf() {
    final Condition tool = new HoldingItem(ToolItem.class);
    final Set<Condition> either =
        Set.of(InWorld.INSTANCE, new AnyOf(Set.of(tool, new HoldingTag(FakeSituation.GUNS))));
    assertTrue(Specificity.moreSpecific(WORLD_GUN, either));
    assertTrue(
        Specificity.moreSpecific(
            Set.of(InWorld.INSTANCE, new HoldingItem(SwordItem.class)), either));
    assertTrue(Specificity.moreSpecific(either, WORLD));
    assertFalse(Specificity.moreSpecific(either, WORLD_GUN));
    assertTrue(Specificity.tie(either, WORLD_SWORD));
  }

  @Test
  @DisplayName("conditions that can never hold together are exclusive")
  void exclusive() {
    assertTrue(Specificity.exclusive(WORLD, NUMBER_SCREEN));
    assertTrue(Specificity.exclusive(NUMBER_SCREEN, WORLD_GUN));
    assertTrue(Specificity.exclusive(NUMBER_SCREEN, TEXT_SCREEN));
    assertFalse(Specificity.exclusive(NUMBER_SCREEN, INTEGER_SCREEN));
    assertFalse(Specificity.exclusive(WORLD_GUN, WORLD_SWORD));
    assertFalse(Specificity.exclusive(NONE, WORLD));
  }

  @Test
  @DisplayName("equal conditions are a tie, and so are two bindings with none")
  void equalIsTie() {
    assertTrue(Specificity.tie(WORLD, Set.of(InWorld.INSTANCE)));
    assertTrue(Specificity.tie(NONE, NONE));
  }

  @Test
  @DisplayName("conditions that can hold together with neither more specific are a tie")
  void overlappingIsTie() {
    assertTrue(Specificity.tie(WORLD_GUN, WORLD_SWORD));
  }

  @Test
  @DisplayName("a pair that resolves by specificity, or never meets, is not a tie")
  void notTie() {
    assertFalse(Specificity.tie(WORLD_GUN, WORLD));
    assertFalse(Specificity.tie(WORLD, WORLD_GUN));
    assertFalse(Specificity.tie(WORLD, NONE));
    assertFalse(Specificity.tie(INTEGER_SCREEN, NUMBER_SCREEN));
    assertFalse(Specificity.tie(WORLD, NUMBER_SCREEN));
    assertFalse(Specificity.tie(NUMBER_SCREEN, TEXT_SCREEN));
  }
}
