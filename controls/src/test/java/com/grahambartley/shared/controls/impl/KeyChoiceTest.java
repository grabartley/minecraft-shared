package com.grahambartley.shared.controls.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import java.util.Set;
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
}
