package com.grahambartley.shared.animation.client.play;

import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClipPose;
import com.grahambartley.shared.animation.client.api.PlayingClip;
import com.grahambartley.shared.animation.client.clip.ClipSource;
import com.grahambartley.shared.animation.client.pose.PoseBlend;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.util.Identifier;

final class PlayerPlays {

  private static final Comparator<Map.Entry<Identifier, ChannelState>> ORDER =
      Comparator.<Map.Entry<Identifier, ChannelState>>comparingInt(
              channel -> channel.getValue().priority())
          .thenComparing(Map.Entry::getKey);

  private final Map<Identifier, ChannelState> channels = new HashMap<>();

  void start(final ClipPlay play, final double now, final int elapsed, final ClipSource clips) {
    channels
        .computeIfAbsent(play.channel().id(), id -> new ChannelState())
        .start(play, now, elapsed, clips);
  }

  void stop(final Identifier channel, final double now, final ClipSource clips) {
    Optional.ofNullable(channels.get(channel)).ifPresent(state -> state.stop(now, clips));
  }

  ClipPose pose(final double now, final ClipSource clips) {
    return ordered().map(state -> state.pose(now, clips)).reduce(ClipPose.REST, PoseBlend::over);
  }

  List<PlayingClip> playing(final double now, final ClipSource clips) {
    return ordered().flatMap(state -> state.playing(now, clips).stream()).toList();
  }

  boolean finished(final double now, final ClipSource clips) {
    channels.values().removeIf(state -> state.finished(now, clips));
    return channels.isEmpty();
  }

  private Stream<ChannelState> ordered() {
    return channels.entrySet().stream().sorted(ORDER).map(Map.Entry::getValue);
  }
}
