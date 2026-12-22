package com.grahambartley.shared.animation.client.clip;

import com.grahambartley.shared.animation.client.api.BonePose;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.loading.math.MathValue;

final class BoneTracks {

  private BoneTracks() {}

  static BonePose at(final BoneAnimation bone, final double ticks) {
    final boolean moves = present(bone.positionKeyFrames()) || present(bone.scaleKeyFrames());
    return new BonePose(
        turn(angles(bone, ticks)),
        position(bone, ticks),
        scale(bone, ticks),
        turns(bone) ? 1.0F : 0.0F,
        moves ? 1.0F : 0.0F,
        0.0F,
        0.0F);
  }

  static boolean turns(final BoneAnimation bone) {
    return present(bone.rotationKeyFrames());
  }

  static Vector3f angles(final BoneAnimation bone, final double ticks) {
    final KeyframeStack<Keyframe<MathValue>> keys = bone.rotationKeyFrames();
    return new Vector3f(
        ClipTrack.at(keys.xKeyframes(), ticks, ClipTrack.TURN_BACK, 0.0F),
        ClipTrack.at(keys.yKeyframes(), ticks, ClipTrack.TURN_BACK, 0.0F),
        ClipTrack.at(keys.zKeyframes(), ticks, ClipTrack.TURN, 0.0F));
  }

  static Vector3f position(final BoneAnimation bone, final double ticks) {
    return plain(bone.positionKeyFrames(), ticks, 0.0F);
  }

  static Quaternionf turn(final Vector3f angles) {
    return new Quaternionf().rotationZYX(angles.z, angles.y, angles.x);
  }

  private static Vector3f scale(final BoneAnimation bone, final double ticks) {
    return plain(bone.scaleKeyFrames(), ticks, 1.0F);
  }

  private static Vector3f plain(
      final KeyframeStack<Keyframe<MathValue>> keys, final double ticks, final float missing) {
    return new Vector3f(
        ClipTrack.at(keys.xKeyframes(), ticks, ClipTrack.PLAIN, missing),
        ClipTrack.at(keys.yKeyframes(), ticks, ClipTrack.PLAIN, missing),
        ClipTrack.at(keys.zKeyframes(), ticks, ClipTrack.PLAIN, missing));
  }

  private static boolean present(final KeyframeStack<Keyframe<MathValue>> keys) {
    return !keys.xKeyframes().isEmpty();
  }
}
