package com.grahambartley.shared.animation.client.clip;

import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;

record LoadedClip(Animation body, Optional<Animation> view) {

  float ticks() {
    return (float) body.length();
  }

  boolean loops() {
    return body.loopType() == Animation.LoopType.LOOP;
  }

  ClipPose at(final float ticks, final boolean sways) {
    return new ClipPose(
        bones(body, ticks),
        view.map(own -> bones(own, ticks))
            .orElseGet(() -> sways ? HandSway.of(body, ticks) : Map.of()));
  }

  private static Map<String, BonePose> bones(final Animation clip, final float ticks) {
    final Map<String, BonePose> bones = new HashMap<>();
    for (final BoneAnimation bone : clip.boneAnimations()) {
      bones.put(bone.boneName(), BoneTracks.at(bone, ticks));
    }
    return bones;
  }
}
