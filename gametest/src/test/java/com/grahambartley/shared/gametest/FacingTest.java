package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class FacingTest {

  @ParameterizedTest
  @CsvSource({"SOUTH, 0", "WEST, 90", "NORTH, 180", "EAST, 270"})
  @DisplayName("each horizontal direction has the yaw a player faces it with")
  void yawOf(Direction direction, float yaw) {
    assertEquals(yaw, Facing.yawOf(direction));
  }

  @ParameterizedTest
  @EnumSource(
      value = Direction.class,
      names = {"UP", "DOWN"})
  @DisplayName("up and down are refused, since yaw cannot face them")
  void vertical(Direction direction) {
    assertThrows(IllegalArgumentException.class, () -> Facing.yawOf(direction));
  }

  @ParameterizedTest
  @CsvSource({
    "30, NONE, 30",
    "30, CLOCKWISE_90, 120",
    "30, CLOCKWISE_180, -150",
    "30, COUNTERCLOCKWISE_90, -60",
    "170, CLOCKWISE_90, -100",
    "-170, COUNTERCLOCKWISE_90, 100",
    "450, NONE, 90"
  })
  @DisplayName("a yaw turns with the test structure's rotation and stays between -180 and 180")
  void rotateYaw(float yaw, BlockRotation rotation, float expected) {
    assertEquals(expected, Facing.rotateYaw(yaw, rotation));
  }

  @ParameterizedTest
  @EnumSource(BlockRotation.class)
  @DisplayName("a rotated direction and its rotated yaw face the same way")
  void matchesBlockRotation(BlockRotation rotation) {
    for (Direction direction : Direction.Type.HORIZONTAL) {
      float rotated = Facing.rotateYaw(Facing.yawOf(direction), rotation);
      assertEquals(
          Facing.yawOf(rotation.rotate(direction)),
          Math.floorMod((int) rotated, 360),
          direction.name());
    }
  }
}
