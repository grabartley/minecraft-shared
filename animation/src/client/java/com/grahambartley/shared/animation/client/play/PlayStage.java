package com.grahambartley.shared.animation.client.play;

import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClipPose;
import com.grahambartley.shared.animation.client.api.PlayingClip;
import com.grahambartley.shared.animation.client.clip.ClipSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Identifier;

final class PlayStage {

  @FunctionalInterface
  interface ClipsByPlayer {

    ClipSource of(int entityId, float tickDelta);
  }

  private static final float WHOLE_TICK = 1.0F;

  private final Map<Integer, PlayerPlays> players = new HashMap<>();
  private final ClipsByPlayer clips;
  private Object world;
  private long ticks;
  private double lastFrame;

  PlayStage(final ClipsByPlayer clips) {
    this.clips = clips;
  }

  void enter(final Object current) {
    if (current != world) {
      world = current;
      players.clear();
    }
  }

  void start(final int entityId, final ClipPlay play, final int elapsed, final PlayedBy by) {
    players
        .computeIfAbsent(entityId, id -> new PlayerPlays())
        .start(play, now(), elapsed, by, clips(entityId, now()));
  }

  void stop(final int entityId, final Identifier channel, final PlayedBy by) {
    final PlayerPlays plays = players.get(entityId);
    if (plays != null) {
      plays.stop(channel, now(), by, clips(entityId, now()));
    }
  }

  ClipPose pose(final int entityId, final float tickDelta) {
    final double at = (double) ticks + tickDelta;
    if (tickDelta < WHOLE_TICK) {
      lastFrame = Math.max(lastFrame, at);
    }
    final PlayerPlays plays = players.get(entityId);
    return plays == null ? ClipPose.REST : plays.pose(at, clips(entityId, at));
  }

  List<PlayingClip> playing(final int entityId, final float tickDelta) {
    final double at = (double) ticks + tickDelta;
    final PlayerPlays plays = players.get(entityId);
    return plays == null ? List.of() : plays.playing(at, clips(entityId, at));
  }

  void tick() {
    ticks++;
    players
        .entrySet()
        .removeIf(plays -> plays.getValue().finished(ticks, clips(plays.getKey(), ticks)));
  }

  void forget(final int entityId) {
    players.remove(entityId);
  }

  private double now() {
    return Math.max(ticks, lastFrame);
  }

  private ClipSource clips(final int entityId, final double at) {
    return clips.of(entityId, (float) (at - ticks));
  }
}
