package com.grahambartley.shared.animation.client.pose;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.Map;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HandPoserTest {

  @Test
  @DisplayName("an item turns about the place it is held")
  void turnsAboutGrip() {
    final MatrixStack matrices = new MatrixStack();
    HandPoser.moveItem(
        matrices, TestPoses.view(Map.of("item_left", TestPoses.raised(90.0))), Arm.LEFT);
    assertAt(new Vector3f(-0.56F, -0.52F, -0.72F), matrices, new Vector3f(-0.56F, -0.52F, -0.72F));
    assertAt(new Vector3f(-0.56F, 0.48F, -0.72F), matrices, new Vector3f(-0.56F, -0.52F, -1.72F));
  }

  @Test
  @DisplayName("a hand moves right, up and back as its clip says, in sixteenths of a block")
  void moves() {
    final MatrixStack matrices = new MatrixStack();
    final BonePose moved = TestPoses.bone(new Vector3f(), new Vector3f(-16.0F, 8.0F, 4.0F), 0.5F);
    HandPoser.moveHand(matrices, TestPoses.view(Map.of("right_hand", moved)), Arm.RIGHT);
    assertAt(new Vector3f(0.5F, 0.25F, 0.125F), matrices, new Vector3f());
  }

  @Test
  @DisplayName("bones a clip leaves alone do not move")
  void untouched() {
    final MatrixStack matrices = new MatrixStack();
    HandPoser.moveArm(matrices, ClipPose.REST, Arm.RIGHT);
    assertEquals(new Matrix4f(), matrices.peek().getPositionMatrix());
  }

  @Test
  @DisplayName("an arm comes into view as the clip that shows it blends in")
  void armShown() {
    final BonePose arm = TestPoses.bone(new Vector3f(), new Vector3f(), 0.25F);
    final ClipPose pose = TestPoses.view(Map.of("left_arm", arm));
    assertEquals(0.25F, HandPoser.armShown(pose, Arm.LEFT));
    assertEquals(0.0F, HandPoser.armShown(pose, Arm.RIGHT));
  }

  private static void assertAt(
      final Vector3f expected, final MatrixStack matrices, final Vector3f point) {
    final Vector3f moved = matrices.peek().getPositionMatrix().transformPosition(point);
    assertTrue(moved.equals(expected, 1e-5F), () -> moved + " is not " + expected);
  }
}
