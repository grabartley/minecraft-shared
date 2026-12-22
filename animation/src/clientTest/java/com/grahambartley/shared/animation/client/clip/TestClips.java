package com.grahambartley.shared.animation.client.clip;

import java.util.ArrayList;
import java.util.List;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.math.value.Constant;

final class TestClips {

  static final KeyframeStack<Keyframe<MathValue>> NONE = new KeyframeStack<>();

  private TestClips() {}

  static Keyframe<MathValue> key(final double length, final double from, final double to) {
    return new Keyframe<>(length, new Constant(from), new Constant(to));
  }

  static KeyframeStack<Keyframe<MathValue>> still(final double x, final double y, final double z) {
    return new KeyframeStack<>(keys(x), keys(y), keys(z));
  }

  static BoneAnimation turned(final String bone, final double x, final double y, final double z) {
    return new BoneAnimation(bone, still(x, y, z), NONE, NONE);
  }

  static Animation clip(final Animation.LoopType loop, final BoneAnimation... bones) {
    return new Animation("clip", 20.0, loop, bones, null);
  }

  private static List<Keyframe<MathValue>> keys(final double value) {
    return new ArrayList<>(List.of(key(0.0, value, value)));
  }
}
