package com.grahambartley.shared.structures.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ExemptionTest {

  @Test
  void movedShiftsOnlyThePosition() {
    assertEquals(
        new Exemption(new Pos(2, 3, 4), "REACH", "why"),
        new Exemption(new Pos(1, 2, 3), "REACH", "why").moved(1, 1, 1));
  }
}
