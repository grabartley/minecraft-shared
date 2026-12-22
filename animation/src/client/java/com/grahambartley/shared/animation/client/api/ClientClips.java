package com.grahambartley.shared.animation.client.api;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.clip.ClipFiles;
import com.grahambartley.shared.animation.client.clip.ExpectedClips;
import com.grahambartley.shared.animation.client.play.ClientPlays;
import java.util.Collection;
import java.util.List;
import java.util.OptionalDouble;
import java.util.function.Supplier;
import net.minecraft.client.network.AbstractClientPlayerEntity;

public final class ClientClips {

  private ClientClips() {}

  public static void start(final AbstractClientPlayerEntity player, final ClipPlay play) {
    ClientPlays.start(player.getId(), play, 0);
  }

  public static void stop(final AbstractClientPlayerEntity player, final ClipChannel channel) {
    ClientPlays.stop(player.getId(), channel.id());
  }

  public static List<PlayingClip> playing(
      final AbstractClientPlayerEntity player, final float tickDelta) {
    return ClientPlays.playing(player, tickDelta);
  }

  public static ClipPose pose(final AbstractClientPlayerEntity player, final float tickDelta) {
    return ClientPlays.pose(player, tickDelta);
  }

  public static OptionalDouble seconds(final Clip clip) {
    return ClipFiles.seconds(clip);
  }

  public static void expect(final Supplier<? extends Collection<Clip>> clips) {
    ExpectedClips.add(clips);
  }
}
