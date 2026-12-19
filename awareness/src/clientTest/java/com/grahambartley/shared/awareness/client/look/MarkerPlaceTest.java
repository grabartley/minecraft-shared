package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

class MarkerPlaceTest {

  private static final BlockPos LENS = new BlockPos(4, 70, -3);

  @Test
  void sitsSixTenthsOfABlockAboveTheHead() {
    assertNear(
        new Vec3d(1.5, 66.55, -2.5), MarkerPlace.aboveHead(new Vec3d(1.5, 64.0, -2.5), 1.95));
  }

  @Test
  void sitsSixTenthsOfABlockOutFromTheFaceALensLooksThrough() {
    assertNear(
        new Vec3d(4.5, 70.5, -3.6), MarkerPlace.inFrontOf(LENS, Optional.of(Direction.NORTH)));
    assertNear(
        new Vec3d(5.6, 70.5, -2.5), MarkerPlace.inFrontOf(LENS, Optional.of(Direction.EAST)));
    assertNear(
        new Vec3d(4.5, 69.4, -2.5), MarkerPlace.inFrontOf(LENS, Optional.of(Direction.DOWN)));
  }

  @Test
  void sitsAboveABlockThatFacesNowhere() {
    assertNear(new Vec3d(4.5, 71.6, -2.5), MarkerPlace.inFrontOf(LENS, Optional.empty()));
  }

  private static void assertNear(final Vec3d expected, final Vec3d actual) {
    assertTrue(
        expected.distanceTo(actual) < 1.0e-9, () -> "expected " + expected + " got " + actual);
  }
}
