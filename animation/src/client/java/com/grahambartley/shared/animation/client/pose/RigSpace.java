package com.grahambartley.shared.animation.client.pose;

import com.grahambartley.shared.animation.client.api.BonePose;
import net.minecraft.util.math.MathHelper;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class RigSpace {

  static final float PIXELS = 16.0F;

  private static final Quaternionf NO_TURN = new Quaternionf();

  private RigSpace() {}

  static Quaternionf worldTurn(final BonePose bone) {
    return NO_TURN.slerp(bone.rotation(), bone.turned(), new Quaternionf());
  }

  static Vector3f worldMove(final BonePose bone) {
    return new Vector3f(-bone.position().x(), bone.position().y(), bone.position().z())
        .mul(bone.moved());
  }

  static Quaternionf modelTurn(final BonePose bone) {
    return flipped(worldTurn(bone));
  }

  static Quaternionf modelTurnFrom(final BonePose bone, final Quaternionf resting) {
    return resting.slerp(
        flipped(new Quaternionf(bone.rotation())), bone.turned(), new Quaternionf());
  }

  static Vector3f modelMove(final BonePose bone) {
    final Vector3f move = worldMove(bone);
    return new Vector3f(-move.x, -move.y, move.z);
  }

  static Vector3f scale(final BonePose bone) {
    return new Vector3f(
        MathHelper.lerp(bone.moved(), 1.0F, bone.scale().x()),
        MathHelper.lerp(bone.moved(), 1.0F, bone.scale().y()),
        MathHelper.lerp(bone.moved(), 1.0F, bone.scale().z()));
  }

  private static Quaternionf flipped(final Quaternionf turn) {
    return new Quaternionf(-turn.x, -turn.y, turn.z, turn.w);
  }
}
