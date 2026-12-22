package com.grahambartley.shared.animation.client.clip;

import java.util.List;
import java.util.function.ToDoubleFunction;
import software.bernie.geckolib.animation.EasingType;
import software.bernie.geckolib.animation.keyframe.AnimationPoint;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.math.value.Constant;

final class ClipTrack {

  static final ToDoubleFunction<MathValue> PLAIN = MathValue::get;
  static final ToDoubleFunction<MathValue> TURN =
      value -> value instanceof Constant ? value.get() : Math.toRadians(value.get());
  static final ToDoubleFunction<MathValue> TURN_BACK =
      value -> value instanceof Constant ? value.get() : -Math.toRadians(value.get());

  private ClipTrack() {}

  static float at(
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
