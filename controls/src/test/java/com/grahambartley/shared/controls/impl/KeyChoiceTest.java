package com.grahambartley.shared.controls.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.Condition;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class KeyChoiceTest {

  private static final Candidate<String> FIRST_POWER =
      new Candidate<>("first power", Set.of(InWorld.INSTANCE));
  private static final Candidate<String> RELOAD =
      new Candidate<>("reload", Set.of(InWorld.INSTANCE, new HoldingTag(FakeSituation.GUNS)));
  private static final Candidate<String> DEPOSIT_ALL =
      new Candidate<>("deposit all", Set.of(new ScreenOpen(Number.class)));
  private static final Candidate<String> VANILLA = new Candidate<>("vanilla", Set.of());
  private static final Candidate<String> SWING =
      new Candidate<>("swing", Set.of(InWorld.INSTANCE, new HoldingTag(FakeSituation.SWORDS)));

  private static final List<Candidate<String>> ON_R = List.of(FIRST_POWER, RELOAD, DEPOSIT_ALL);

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
  @DisplayName("with a gun held, reload wins over the first power")
  void gunHeld() {
    assertEquals(
        Optional.of("reload"),
        KeyChoice.choose(ON_R, FakeSituation.worldHolding(FakeSituation.GUNS), "first power"));
    assertEquals(
        List.of("reload"), KeyChoice.winners(ON_R, FakeSituation.worldHolding(FakeSituation.GUNS)));
  }

  @Test
  @DisplayName("with no gun held, the first power wins")
  void noGun() {
    assertEquals(
        Optional.of("first power"), KeyChoice.choose(ON_R, FakeSituation.world(), "reload"));
  }

  @Test
  @DisplayName("a screen binding wins in its screen and nowhere else")
  void screenBinding() {
    assertEquals(
        Optional.of("deposit all"),
        KeyChoice.choose(ON_R, FakeSituation.inScreen(Integer.class), "first power"));
    assertEquals(
        Optional.empty(), KeyChoice.choose(ON_R, FakeSituation.inScreen(String.class), "reload"));
  }

  @Test
  @DisplayName("a binding with no conditions wins when nothing more specific applies")
  void noConditions() {
    final List<Candidate<String>> onKey = List.of(VANILLA, RELOAD, DEPOSIT_ALL);
    assertEquals(Optional.of("vanilla"), KeyChoice.choose(onKey, FakeSituation.world(), "reload"));
    assertEquals(
        Optional.of("vanilla"),
        KeyChoice.choose(onKey, FakeSituation.inScreen(String.class), null));
    assertEquals(
        Optional.of("reload"),
        KeyChoice.choose(onKey, FakeSituation.worldHolding(FakeSituation.GUNS), "vanilla"));
  }

  @Test
  @DisplayName("nothing gets the press when no binding's conditions hold")
  void nothingHolds() {
    assertEquals(Optional.empty(), KeyChoice.choose(ON_R, FakeSituation.nowhere(), "first power"));
  }

  @Test
  @DisplayName("a tie keeps vanilla's pick when it is one of the tied bindings")
  void tieKeepsVanilla() {
    final FakeSituation both =
        new FakeSituation(
            true,
            Optional.empty(),
            Set.of(FakeSituation.GUNS, FakeSituation.SWORDS),
            Set.of(),
            Set.of());
    final List<Candidate<String>> onKey = List.of(RELOAD, SWING);
    assertEquals(List.of("reload", "swing"), KeyChoice.winners(onKey, both));
    assertEquals(Optional.of("swing"), KeyChoice.choose(onKey, both, "swing"));
    assertEquals(Optional.of("reload"), KeyChoice.choose(onKey, both, "reload"));
  }

  @Test
  @DisplayName("a tie goes to the first tied binding when vanilla picked a loser")
  void tieWithoutVanilla() {
    final FakeSituation both =
        new FakeSituation(
            true,
            Optional.empty(),
            Set.of(FakeSituation.GUNS, FakeSituation.SWORDS),
            Set.of(),
            Set.of());
    assertEquals(
        Optional.of("reload"),
        KeyChoice.choose(List.of(FIRST_POWER, RELOAD, SWING), both, "first power"));
  }

  @Test
  @DisplayName("more conditions that include all of the other's are more specific")
  void moreSpecific() {
    assertTrue(KeyChoice.moreSpecific(WORLD_GUN, WORLD));
    assertTrue(KeyChoice.moreSpecific(WORLD, NONE));
    assertTrue(KeyChoice.moreSpecific(NUMBER_SCREEN, NONE));
    assertFalse(KeyChoice.moreSpecific(WORLD, WORLD_GUN));
    assertFalse(KeyChoice.moreSpecific(WORLD, WORLD));
    assertFalse(KeyChoice.moreSpecific(WORLD_GUN, WORLD_SWORD));
  }

  @Test
  @DisplayName("a narrower screen is more specific than a wider one")
  void narrowerScreen() {
    assertTrue(KeyChoice.moreSpecific(INTEGER_SCREEN, NUMBER_SCREEN));
    assertFalse(KeyChoice.moreSpecific(NUMBER_SCREEN, INTEGER_SCREEN));
  }

  @Test
  @DisplayName("a narrower held item class is more specific than a wider one")
  void narrowerItem() {
    final Set<Condition> worldTool = Set.of(InWorld.INSTANCE, new HoldingItem(ToolItem.class));
    final Set<Condition> worldSword = Set.of(InWorld.INSTANCE, new HoldingItem(SwordItem.class));
    assertTrue(KeyChoice.moreSpecific(worldSword, worldTool));
    assertTrue(KeyChoice.moreSpecific(worldTool, WORLD));
    assertFalse(KeyChoice.moreSpecific(worldTool, worldSword));
    assertFalse(KeyChoice.tie(worldSword, worldTool));
  }

  @Test
  @DisplayName("one part, or a narrower one, is more specific than any of several")
  void anyOf() {
    final Condition tool = new HoldingItem(ToolItem.class);
    final Set<Condition> either =
        Set.of(InWorld.INSTANCE, new AnyOf(Set.of(tool, new HoldingTag(FakeSituation.GUNS))));
    assertTrue(KeyChoice.moreSpecific(WORLD_GUN, either));
    assertTrue(
        KeyChoice.moreSpecific(Set.of(InWorld.INSTANCE, new HoldingItem(SwordItem.class)), either));
    assertTrue(KeyChoice.moreSpecific(either, WORLD));
    assertFalse(KeyChoice.moreSpecific(either, WORLD_GUN));
    assertTrue(KeyChoice.tie(either, WORLD_SWORD));
  }

  @Test
  @DisplayName("conditions that can never hold together are exclusive")
  void exclusive() {
    assertTrue(KeyChoice.exclusive(WORLD, NUMBER_SCREEN));
    assertTrue(KeyChoice.exclusive(NUMBER_SCREEN, WORLD_GUN));
    assertTrue(KeyChoice.exclusive(NUMBER_SCREEN, TEXT_SCREEN));
    assertFalse(KeyChoice.exclusive(NUMBER_SCREEN, INTEGER_SCREEN));
    assertFalse(KeyChoice.exclusive(WORLD_GUN, WORLD_SWORD));
    assertFalse(KeyChoice.exclusive(NONE, WORLD));
  }

  @Test
  @DisplayName("equal conditions are a tie, and so are two bindings with none")
  void equalIsTie() {
    assertTrue(KeyChoice.tie(WORLD, Set.of(InWorld.INSTANCE)));
    assertTrue(KeyChoice.tie(NONE, NONE));
  }

  @Test
  @DisplayName("conditions that can hold together with neither more specific are a tie")
  void overlappingIsTie() {
    assertTrue(KeyChoice.tie(WORLD_GUN, WORLD_SWORD));
  }

  @Test
  @DisplayName("a pair that resolves by specificity, or never meets, is not a tie")
  void notTie() {
    assertFalse(KeyChoice.tie(WORLD_GUN, WORLD));
    assertFalse(KeyChoice.tie(WORLD, WORLD_GUN));
    assertFalse(KeyChoice.tie(WORLD, NONE));
    assertFalse(KeyChoice.tie(INTEGER_SCREEN, NUMBER_SCREEN));
    assertFalse(KeyChoice.tie(WORLD, NUMBER_SCREEN));
    assertFalse(KeyChoice.tie(NUMBER_SCREEN, TEXT_SCREEN));
  }
}
