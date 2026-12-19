package com.grahambartley.shared.controls;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConditionsTest {

  @Test
  @DisplayName("every factory gives an equal condition for equal input")
  void equalInput() {
    assertSame(Conditions.inWorld(), Conditions.inWorld());
    assertEquals(Conditions.screen(Number.class), Conditions.screen(Number.class));
    assertEquals(Conditions.holding(FakeSituation.GUNS), Conditions.holding(FakeSituation.GUNS));
  }

  @Test
  @DisplayName("a missing screen type or tag is refused")
  void refusesNull() {
    assertThrows(NullPointerException.class, () -> Conditions.screen(null));
    assertThrows(NullPointerException.class, () -> Conditions.holding(null));
  }
}
