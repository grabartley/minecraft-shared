package com.grahambartley.shared.animation.client.pose;

import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.joml.Vector3f;

public final class HandPoser {

  static final Vector3f SHOULDER = new Vector3f(0.35F, -0.25F, 0.0F);
  static final Vector3f GRIP = new Vector3f(0.56F, -0.52F, -0.72F);

  private HandPoser() {}

  public static void moveHand(final MatrixStack matrices, final ClipPose pose, final Arm side) {
    move(matrices, pose.viewBone(Bones.hand(side)), SHOULDER, side);
  }

  public static void moveArm(final MatrixStack matrices, final ClipPose pose, final Arm side) {
    move(matrices, pose.viewBone(Bones.arm(side)), GRIP, side);
  }

  public static void moveItem(final MatrixStack matrices, final ClipPose pose, final Arm side) {
    move(matrices, pose.viewBone(Bones.item(side)), GRIP, side);
  }

  public static float armShown(final ClipPose pose, final Arm side) {
    final BonePose arm = pose.viewBone(Bones.arm(side));
    return Math.max(arm.turned(), arm.moved());
  }

  private static void move(
      final MatrixStack matrices, final BonePose bone, final Vector3f pivot, final Arm side) {
    if (bone.turned() <= 0.0F && bone.moved() <= 0.0F) {
      return;
    }
    final float x = side == Arm.RIGHT ? pivot.x : -pivot.x;
    final Vector3f moved = RigSpace.worldMove(bone).div(RigSpace.PIXELS);
    final Vector3f scale = RigSpace.scale(bone);
    matrices.translate(moved.x + x, moved.y + pivot.y, moved.z + pivot.z);
    matrices.multiply(RigSpace.worldTurn(bone));
    matrices.scale(scale.x, scale.y, scale.z);
    matrices.translate(-x, -pivot.y, -pivot.z);
  }
}
