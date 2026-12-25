package com.grahambartley.shared.animation.client.play;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import com.grahambartley.shared.animation.client.clip.ClipSource;
import java.util.Map;
import net.minecraft.util.Identifier;
import org.joml.Quaternionf;
import org.joml.Vector3f;

record FakeClips(boolean loops, float length) implements ClipSource {

  static final float LENGTH = 10.0F;
  static final Clip RISE = new Clip(Identifier.of("test", "player"), "rise");
  static final Clip SINK = new Clip(Identifier.of("test", "player"), "sink");
  static final Clip MISSING = new Clip(Identifier.of("test", "player"), "missing");
  static final Clip NOD = new Clip(Identifier.of("test", "player"), "nod");

  FakeClips(final boolean loops) {
    this(loops, LENGTH);
  }

  static ClipPlay once(final Clip clip) {
    return ClipPlay.once(clip, ClipChannel.ACTION).blending(4, 4);
  }

  static ClipPlay held(final Clip clip) {
    return ClipPlay.held(clip, ClipChannel.ACTION).blending(4, 4);
  }

  static float shown(final ClipPose pose, final String bone) {
    final BonePose shown = pose.bodyBone(bone);
    return shown.position().y() * shown.moved();
  }

  @Override
  public boolean has(final Clip clip) {
    return !clip.equals(MISSING);
  }

  @Override
  public float ticks(final Clip clip) {
    return has(clip) ? length : 0.0F;
  }

  @Override
  public boolean loops(final Clip clip) {
    return loops;
  }

  @Override
  public ClipPose pose(final ClipPlay play, final float ticks) {
    if (!has(play.clip())) {
      return ClipPose.REST;
    }
    final float height = play.clip().equals(SINK) ? -100.0F : 100.0F + ticks;
    final BonePose moved =
        new BonePose(
            new Quaternionf(),
            new Vector3f(0.0F, height, 0.0F),
            BonePose.REST.scale(),
            0.0F,
            1.0F,
            0.0F,
            0.0F);
    return new ClipPose(Map.of(play.clip().equals(NOD) ? "head" : "body", moved), Map.of());
  }
}
