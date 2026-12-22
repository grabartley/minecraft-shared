package com.grahambartley.shared.animation.client.play;

import com.grahambartley.shared.animation.api.ClipOption;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.clip.ClipSource;

record ClipTime(ClipPlay play, float authored, boolean loops) {

  static ClipTime of(final ClipPlay play, final ClipSource clips) {
    return new ClipTime(play, clips.ticks(play.clip()), clips.loops(play.clip()));
  }

  float end() {
    return play.held() ? Float.POSITIVE_INFINITY : lead() + length();
  }

  float into(final float elapsed) {
    final float length = length();
    if (length <= 0.0F) {
      return 0.0F;
    }
    final float played = Math.max(0.0F, elapsed - lead());
    final float within = play.held() && loops ? played % length : Math.min(played, length);
    return within / length * authored;
  }

  private float lead() {
    return play.has(ClipOption.WAITS_FOR_BLEND) ? play.blendIn() : 0.0F;
  }

  private float length() {
    return play.ticks() > 0 ? play.ticks() : authored;
  }
}
