package com.grahambartley.shared.animation.client.play;

import com.grahambartley.shared.animation.api.ClipOption;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClipPose;
import com.grahambartley.shared.animation.client.api.PlayingClip;
import com.grahambartley.shared.animation.client.clip.ClipSource;
import com.grahambartley.shared.animation.client.pose.PoseBlend;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.util.math.MathHelper;

final class ChannelState {

  private ClipPose from = ClipPose.REST;
  private Optional<ClipPlay> play = Optional.empty();
  private double startedAt;
  private int blend = ClipPlay.MIN_BLEND;
  private int priority;
  private PlayedBy starter = PlayedBy.SERVER;

  void start(
      final ClipPlay next,
      final double now,
      final int elapsed,
      final PlayedBy by,
      final ClipSource clips) {
    starter = by;
    if (next.held() && play.filter(next::equals).isPresent()) {
      return;
    }
    from = pose(now, clips);
    play = Optional.of(next);
    startedAt = now - elapsed;
    blend = next.blendIn();
    priority = next.channel().priority();
  }

  void stop(final double now, final PlayedBy by, final ClipSource clips) {
    if (!by.mayStop(starter)) {
      return;
    }
    play.ifPresent(
        stopped -> {
          from = pose(now, clips);
          play = Optional.empty();
          startedAt = now;
          blend = stopped.blendOut();
        });
  }

  int priority() {
    return priority;
  }

  ClipPose pose(final double now, final ClipSource clips) {
    final float elapsed = elapsed(now);
    return PoseBlend.between(
        from,
        play.map(playing -> target(playing, elapsed, clips)).orElse(ClipPose.REST),
        elapsed / blend);
  }

  Optional<PlayingClip> playing(final double now, final ClipSource clips) {
    final float elapsed = elapsed(now);
    return play.filter(playing -> clips.has(playing.clip()))
        .flatMap(
            playing -> {
              final ClipTime time = ClipTime.of(playing, clips);
              return elapsed > time.end()
                  ? Optional.empty()
                  : Optional.of(
                      new PlayingClip(
                          playing, time.into(elapsed) / (float) SharedConstants.TICKS_PER_SECOND));
            });
  }

  boolean finished(final double now, final ClipSource clips) {
    final float elapsed = elapsed(now);
    final float over =
        play.map(playing -> ClipTime.of(playing, clips).end() + playing.blendOut()).orElse(0.0F);
    return elapsed >= Math.max(blend, over);
  }

  private static ClipPose target(final ClipPlay play, final float elapsed, final ClipSource clips) {
    final ClipTime time = ClipTime.of(play, clips);
    final ClipPose pose = clips.pose(play, time.into(elapsed));
    return elapsed <= time.end()
        ? pose
        : PoseBlend.between(
            pose,
            ClipPose.REST,
            MathHelper.clamp((elapsed - time.end()) / play.blendOut(), 0.0F, 1.0F));
  }

  private float elapsed(final double now) {
    return (float) Math.max(0.0, now - startedAt);
  }

  private record ClipTime(ClipPlay play, float authored, boolean loops) {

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
}
