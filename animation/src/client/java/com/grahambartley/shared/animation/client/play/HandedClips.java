package com.grahambartley.shared.animation.client.play;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClipPose;
import com.grahambartley.shared.animation.client.clip.ClipSource;
import com.grahambartley.shared.animation.client.pose.HandedPose;
import net.minecraft.util.Arm;

record HandedClips(ClipSource authored, Arm mainArm) implements ClipSource {

  @Override
  public boolean has(final Clip clip) {
    return authored.has(clip);
  }

  @Override
  public float ticks(final Clip clip) {
    return authored.ticks(clip);
  }

  @Override
  public boolean loops(final Clip clip) {
    return authored.loops(clip);
  }

  @Override
  public ClipPose pose(final ClipPlay play, final float ticks) {
    return has(play.clip())
        ? HandedPose.of(authored.pose(play, ticks), play, mainArm)
        : ClipPose.REST;
  }
}
