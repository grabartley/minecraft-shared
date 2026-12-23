package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TabRowTest {

  @Test
  @DisplayName("Tabs stand on the panel side by side, each as wide as its icon and name")
  void sideBySide() {
    final TabRow row = TabRow.of(100, 50, 200, List.of(30, 40));
    assertEquals(50, row.y() + TabRow.HEIGHT);
    assertEquals(List.of(100, 160), row.lefts());
    assertEquals(List.of(58, 68), row.widths());
    assertEquals(30, row.nameRoom(0));
    assertEquals(124, row.nameX(0));
  }

  @Test
  @DisplayName("Tabs that would run past the panel share its width")
  void share() {
    final TabRow row = TabRow.of(0, 50, 200, List.of(90, 90, 90, 20));
    final int last = row.lefts().size() - 1;
    assertTrue(row.lefts().get(last) + row.widths().get(last) <= 200);
    assertTrue(row.nameRoom(0) < 90);
  }

  @Test
  @DisplayName("Tabs with no room for a name keep their icon")
  void noNameRoom() {
    assertEquals(0, TabRow.of(0, 50, 60, List.of(90, 90, 90)).nameRoom(1));
  }

  @Test
  @DisplayName("The pointer finds the tab under it and nothing in the gaps or outside")
  void at() {
    final TabRow row = TabRow.of(100, 50, 200, List.of(30, 40));
    assertEquals(OptionalInt.of(0), row.at(100, 30));
    assertEquals(OptionalInt.of(1), row.at(160, 49.9));
    assertEquals(OptionalInt.empty(), row.at(158.5, 40));
    assertEquals(OptionalInt.empty(), row.at(100, 50));
    assertEquals(OptionalInt.empty(), row.at(99, 40));
  }
}
