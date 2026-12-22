package com.grahambartley.shared.chunks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SurfaceRingTest {

  private static final BlockPos CENTRE = new BlockPos(-300, 70, 1200);
  private static final double ROUNDING = 0.75;

  @ParameterizedTest
  @CsvSource({"16, 24", "64, 96", "0, 10", "30, 30"})
  void aColumnIsInTheRingToTheNearestBlockAndAtTheCentresHeight(
      final double nearest, final double farthest) {
    final SurfaceRing ring = new SurfaceRing(nearest, farthest);
    final Random random = Random.create(303L);
    for (int draw = 0; draw < 500; draw++) {
      final BlockPos column = ring.column(CENTRE, random);
      final double east = column.getX() - CENTRE.getX();
      final double south = column.getZ() - CENTRE.getZ();
      final double away = Math.sqrt(east * east + south * south);
      assertTrue(away >= nearest - ROUNDING && away <= farthest + ROUNDING, column.toString());
      assertEquals(CENTRE.getY(), column.getY());
    }
  }

  @Test
  void columnsFallOnEverySideOfTheCentre() {
    final SurfaceRing ring = new SurfaceRing(64.0, 96.0);
    final Random random = Random.create(303L);
    final boolean[] sides = new boolean[4];
    for (int draw = 0; draw < 200; draw++) {
      final BlockPos column = ring.column(CENTRE, random);
      final int east = column.getX() > CENTRE.getX() ? 1 : 0;
      final int south = column.getZ() > CENTRE.getZ() ? 2 : 0;
      sides[east + south] = true;
    }
    assertTrue(sides[0] && sides[1] && sides[2] && sides[3]);
  }

  @ParameterizedTest
  @CsvSource({
    "63, 0, 0, false",
    "64, 0, 0, true",
    "0, 0, -96, true",
    "0, 0, 97, false",
    "60, 0, 60, true",
    "70, 0, 70, false",
    "64, 200, 0, true",
  })
  void aRingHoldsColumnsByTheirDistanceAcrossTheGround(
      final int east, final int up, final int south, final boolean held) {
    assertEquals(held, new SurfaceRing(64.0, 96.0).holds(CENTRE, CENTRE.add(east, up, south)));
  }

  @ParameterizedTest
  @CsvSource({"-1, 5", "6, 5", "NaN, 5", "0, NaN", "0, Infinity"})
  void aRingThatCannotExistIsRefused(final double nearest, final double farthest) {
    assertThrows(IllegalArgumentException.class, () -> new SurfaceRing(nearest, farthest));
  }
}
