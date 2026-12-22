package com.grahambartley.shared.animation.api;

import com.grahambartley.shared.animation.sync.ServerClips;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;

public final class PlayerClips {

  private PlayerClips() {}

  public static void start(final ServerPlayerEntity player, final ClipPlay play) {
    ServerClips.start(player, play, false);
  }

  public static void startForOthers(final ServerPlayerEntity player, final ClipPlay play) {
    ServerClips.start(player, play, true);
  }

  public static void stop(final ServerPlayerEntity player, final ClipChannel channel) {
    ServerClips.stop(player, channel);
  }

  public static Optional<ClipPlay> playing(
      final ServerPlayerEntity player, final ClipChannel channel) {
    return ServerClips.playing(player, channel);
  }
}
