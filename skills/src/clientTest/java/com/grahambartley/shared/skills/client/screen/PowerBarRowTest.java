package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerBarRowTest {

  @Test
  @DisplayName("The bar sits in the middle of the panel")
  void centred() {
    final SkillLayout layout =
        SkillLayout.of(427, 240, new SkillLayout.Needs(List.of(2), 3, 26, 150, 80, true, true, 0));
    final PowerBarRow row = PowerBarRow.in(layout);
    assertEquals(layout.centre(), row.left() + PowerBarRow.WIDTH / 2);
    assertEquals(layout.powerBarY(), row.top());
  }

  @Test
  @DisplayName("The pointer finds the slot under it and nothing in the gaps or outside")
  void at() {
    final PowerBarRow row = new PowerBarRow(10, 20);
    assertEquals(OptionalInt.of(0), row.at(10, 20));
    assertEquals(OptionalInt.of(4), row.at(row.slotX(4) + PowerBarRow.SLOT - 1, 20));
    assertEquals(OptionalInt.empty(), row.at(10 + PowerBarRow.SLOT, 20));
    assertEquals(OptionalInt.empty(), row.at(row.slotX(4) + PowerBarRow.SLOT, 20));
    assertEquals(OptionalInt.empty(), row.at(10, 19));
    assertEquals(OptionalInt.empty(), row.at(10, 20 + PowerBarRow.SLOT));
  }
}
