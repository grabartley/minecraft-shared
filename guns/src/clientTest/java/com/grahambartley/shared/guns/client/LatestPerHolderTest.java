package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LatestPerHolderTest {

  private final LatestPerHolder<String> wisps = new LatestPerHolder<>(MuzzleWisps.MOST);

  @Test
  @DisplayName("a fourth wisp pushes out the oldest of the same holder")
  void oldestGoes() {
    assertEquals(Optional.empty(), wisps.add(1, "a"));
    assertEquals(Optional.empty(), wisps.add(1, "b"));
    assertEquals(Optional.empty(), wisps.add(1, "c"));
    assertEquals(Optional.of("a"), wisps.add(1, "d"));
    assertEquals(Optional.of("b"), wisps.add(1, "e"));
    assertEquals(List.of("c", "d", "e"), wisps.all());
  }

  @Test
  @DisplayName("each holder has their own limit")
  void perHolder() {
    List.of("a", "b", "c").forEach(wisp -> wisps.add(1, wisp));
    assertEquals(Optional.empty(), wisps.add(2, "theirs"));
    assertEquals(List.of("a", "b", "c", "theirs"), wisps.all());
  }

  @Test
  @DisplayName("a wisp that is gone leaves room for the next")
  void leavesRoom() {
    List.of("a", "b", "c").forEach(wisp -> wisps.add(1, wisp));
    wisps.removeIf("b"::equals);
    assertEquals(Optional.empty(), wisps.add(1, "d"));
    assertEquals(List.of("a", "c", "d"), wisps.all());
    wisps.clear();
    assertEquals(List.of(), wisps.all());
  }
}
