package com.grahambartley.shared.animation.client.clip;

import com.grahambartley.shared.animation.client.api.BonePose;
import java.util.List;
import java.util.function.ToDoubleFunction;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.EasingType;
import software.bernie.geckolib.animation.keyframe.AnimationPoint;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.math.value.Constant;

final class BoneTracks {

  private static final ToDoubleFunction<MathValue> PLAIN = MathValue::get;
  private static final ToDoubleFunction<MathValue> TURN =
      value -> value instanceof Constant ? value.get() : Math.toRadians(value.get());
  private static final ToDoubleFunction<MathValue> TURN_BACK =
      value -> value instanceof Constant ? value.get() : -Math.toRadians(value.get());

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
        sampled(keys.xKeyframes(), ticks, TURN_BACK, 0.0F),
        sampled(keys.yKeyframes(), ticks, TURN_BACK, 0.0F),
        sampled(keys.zKeyframes(), ticks, TURN, 0.0F));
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
        sampled(keys.xKeyframes(), ticks, PLAIN, missing),
        sampled(keys.yKeyframes(), ticks, PLAIN, missing),
        sampled(keys.zKeyframes(), ticks, PLAIN, missing));
  }

  private static boolean present(final KeyframeStack<Keyframe<MathValue>> keys) {
    return !keys.xKeyframes().isEmpty();
  }

  private static float sampled(
      final List<Keyframe<MathValue>> keys,
      final double ticks,
      final ToDoubleFunction<MathValue> value,
      final float missing) {
    double elapsed = 0.0;
    for (final Keyframe<MathValue> key : keys) {
      if (ticks < elapsed + key.length()) {
        return (float)
            EasingType.lerpWithOverride(
                new AnimationPoint(
                    key,
                    Math.max(0.0, ticks - elapsed),
                    key.length(),
                    value.applyAsDouble(key.startValue()),
                    value.applyAsDouble(key.endValue())),
                null);
      }
      elapsed += key.length();
    }
    return keys.isEmpty() ? missing : (float) value.applyAsDouble(keys.getLast().endValue());
  }
}
