package com.grahambartley.shared.grapple.pull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PullAnswerTest {

  @Test
  @DisplayName("the ticks before a player first comes closer are counted, and no more after that")
  void countsUntilCloser() {
    final PullAnswer still = PullAnswer.awaitedFrom(10.0).at(10.0).at(10.0);
    assertFalse(still.seen());

    final PullAnswer moved = still.at(9.5);
    assertTrue(moved.seen());
    assertEquals(3, moved.ticks());
    assertEquals(moved, moved.at(9.5).at(12.0));
  }

  @Test
  @DisplayName("a player falling away answers as soon as they turn back")
  void fallingAway() {
    final PullAnswer turned = PullAnswer.awaitedFrom(10.0).at(11.0).at(12.0).at(11.5);
    assertTrue(turned.seen());
    assertEquals(3, turned.ticks());
  }
}
