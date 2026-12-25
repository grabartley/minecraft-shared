package com.grahambartley.shared.awareness.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

class WatcherPlacesTest {

  private static final BlockPos LENS = new BlockPos(4, 70, -3);

  @Test
  void sitsSixTenthsOfABlockAboveTheHead() {
    assertNear(
        new Vec3d(1.5, 66.55, -2.5), WatcherPlaces.aboveHead(new Vec3d(1.5, 64.0, -2.5), 1.95));
  }

  @Test
  void sitsSixTenthsOfABlockOutFromTheFaceALensLooksThrough() {
    assertNear(
        new Vec3d(4.5, 70.5, -3.6), WatcherPlaces.inFrontOf(LENS, Optional.of(Direction.NORTH)));
    assertNear(
        new Vec3d(5.6, 70.5, -2.5), WatcherPlaces.inFrontOf(LENS, Optional.of(Direction.EAST)));
    assertNear(
        new Vec3d(4.5, 69.4, -2.5), WatcherPlaces.inFrontOf(LENS, Optional.of(Direction.DOWN)));
  }

  @Test
  void sitsAboveABlockThatFacesNowhere() {
    assertNear(new Vec3d(4.5, 71.6, -2.5), WatcherPlaces.inFrontOf(LENS, Optional.empty()));
  }

  private static void assertNear(final Vec3d expected, final Vec3d actual) {
    assertTrue(
        expected.distanceTo(actual) < 1.0e-9, () -> "expected " + expected + " got " + actual);
  }

  @Test
  void aFullFacingWinsOverAHorizontalOne() {
    assertEquals(
        Optional.of(Direction.DOWN),
        WatcherPlaces.facing(Optional.of(Direction.DOWN), Optional.of(Direction.NORTH)));
  }

  @Test
  void aHorizontalFacingIsUsedWhenThereIsNoFullOne() {
    assertEquals(
        Optional.of(Direction.EAST),
        WatcherPlaces.facing(Optional.empty(), Optional.of(Direction.EAST)));
  }

  @Test
  void aBlockWithNoFacingHasNone() {
    assertEquals(Optional.empty(), WatcherPlaces.facing(Optional.empty(), Optional.empty()));
  }
}
