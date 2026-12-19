package com.grahambartley.shared.controls;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CandidateTest {

  @Test
  @DisplayName("holds only when every condition holds")
  void holds() {
    final Candidate<String> reload =
        new Candidate<>(
            "reload", Set.of(Conditions.inWorld(), Conditions.holding(FakeSituation.GUNS)));
    assertTrue(reload.holds(FakeSituation.worldHolding(FakeSituation.GUNS)));
    assertFalse(reload.holds(FakeSituation.world()));
    assertFalse(reload.holds(FakeSituation.inScreenHolding(Object.class, FakeSituation.GUNS)));
  }

  @Test
  @DisplayName("a binding with no conditions always holds")
  void noConditions() {
    final Candidate<String> jump = new Candidate<>("jump", Set.of());
    assertTrue(jump.holds(FakeSituation.world()));
    assertTrue(jump.holds(FakeSituation.inScreen(Object.class)));
    assertTrue(jump.holds(FakeSituation.nowhere()));
  }

  @Test
  @DisplayName("keeps its own copy of the conditions")
  void copiesConditions() {
    final Set<Condition> conditions = new HashSet<>(Set.of(Conditions.inWorld()));
    final Candidate<String> power = new Candidate<>("power", conditions);
    conditions.add(Conditions.holding(FakeSituation.GUNS));
    assertEquals(Set.of(Conditions.inWorld()), power.conditions());
  }

  @Test
  @DisplayName("a missing binding is refused")
  void refusesNull() {
    assertThrows(NullPointerException.class, () -> new Candidate<>(null, Set.of()));
  }
}
