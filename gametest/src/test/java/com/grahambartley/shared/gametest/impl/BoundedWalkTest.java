package com.grahambartley.shared.gametest.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BoundedWalkTest {

  @ParameterizedTest
  @CsvSource({"0, 0", "1, 1", "3, 3", "5, 3"})
  @DisplayName("a walk stops at its limit or at the last entry")
  void stops(int limit, int expected) {
    BoundedWalk<Integer> walk = walk(ObjectArrayList.of(1, 2, 3), limit);
    List<Integer> seen = new ArrayList<>();
    walk.forEachRemaining(seen::add);
    assertEquals(List.of(1, 2, 3).subList(0, expected), seen);
    assertThrows(NoSuchElementException.class, walk::next);
  }

  @Test
  @DisplayName("an entry removed as it is walked does not cost another its turn")
  void removes() {
    ObjectArrayList<Integer> entries = ObjectArrayList.of(1, 2, 3);
    BoundedWalk<Integer> walk = walk(entries, 2);
    walk.next();
    walk.remove();
    assertEquals(2, walk.next());
    walk.remove();
    assertFalse(walk.hasNext());
    assertEquals(List.of(3), entries);
  }

  private static BoundedWalk<Integer> walk(ObjectArrayList<Integer> entries, int limit) {
    return new BoundedWalk<>(entries.iterator(), limit);
  }
}
