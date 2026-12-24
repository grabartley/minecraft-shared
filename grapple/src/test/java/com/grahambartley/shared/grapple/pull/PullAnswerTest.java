package com.grahambartley.shared.grapple.pull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PullAnswerTest {

  private static final Vec3d START = new Vec3d(3.0, 70.0, 3.0);

  @ParameterizedTest
  @CsvSource({"0.2, 0.0, 0.0", "0.0, 0.2, 0.0", "0.0, 0.0, -0.2", "0.2, -0.5, 0.0"})
  @DisplayName("the ticks before a player first moves along or up are counted, and no more after")
  void countsUntilPulled(final double x, final double y, final double z) {
    final PullAnswer still = PullAnswer.awaitedFrom(START).at(START).at(START);
    assertFalse(still.seen());

    final PullAnswer moved = still.at(START.add(x, y, z));
    assertTrue(moved.seen());
    assertEquals(3, moved.ticks());
    assertEquals(moved, moved.at(START).at(START.add(1.0, 0.0, 0.0)));
  }

  @Test
  @DisplayName("falling is not an answer")
  void falling() {
    final PullAnswer fallen =
        PullAnswer.awaitedFrom(START).at(START.add(0.0, -0.1, 0.0)).at(START.add(0.0, -0.3, 0.0));
    assertFalse(fallen.seen());
    assertEquals(2, fallen.ticks());
  }
}
