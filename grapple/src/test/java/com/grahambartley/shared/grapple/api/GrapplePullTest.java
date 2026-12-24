package com.grahambartley.shared.grapple.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GrapplePullTest {

  private static final Identifier ID = Identifier.of("test", "pull");
  private static final BlockPos BLOCK = new BlockPos(3, 70, -4);

  @Test
  @DisplayName("a pull short of a block aims at the middle of the block")
  void shortOf() {
    assertEquals(
        new GrapplePull(
            ID,
            BLOCK,
            new Vec3d(3.5, 70.5, -3.5),
            GrappleArrival.SHORT_OF_TARGET,
            1.5,
            0.15,
            128.0,
            false),
        GrapplePull.shortOf(ID, BLOCK, 1.5, 0.15, 128.0));
  }

  @Test
  @DisplayName("a pull onto a ledge aims at the edge that was looked at")
  void onto() {
    final Vec3d edge = new Vec3d(3.0, 71.0, -3.8);
    final GrappleLedge ledge = new GrappleLedge(BLOCK, edge, new Vec3d(3.5, 71.0, -3.5));
    assertEquals(
        new GrapplePull(ID, BLOCK, edge, GrappleArrival.ONTO_LEDGE, 2.0, 0.5, 24.0, true),
        GrapplePull.onto(ID, ledge, 2.0, 0.5, 24.0).sparingFall());
  }

  @Test
  @DisplayName("a block position that moves on does not move the pull")
  void keepsItsBlock() {
    final BlockPos.Mutable moving = BLOCK.mutableCopy();
    final GrapplePull pull = GrapplePull.shortOf(ID, moving, 1.0, 1.0, 1.0);
    moving.move(5, 5, 5);
    assertEquals(BLOCK, pull.block());
  }

  @ParameterizedTest
  @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY})
  @DisplayName("a speed, acceleration or range that is not a number is refused")
  void finite(final double bad) {
    assertThrows(
        IllegalArgumentException.class, () -> GrapplePull.shortOf(ID, BLOCK, bad, 1.0, 1.0));
    assertThrows(
        IllegalArgumentException.class, () -> GrapplePull.shortOf(ID, BLOCK, 1.0, bad, 1.0));
    assertThrows(
        IllegalArgumentException.class, () -> GrapplePull.shortOf(ID, BLOCK, 1.0, 1.0, bad));
  }
}
