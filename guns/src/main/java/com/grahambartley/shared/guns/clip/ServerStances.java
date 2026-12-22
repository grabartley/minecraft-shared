package com.grahambartley.shared.guns.clip;

import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.api.PlayerClips;
import com.grahambartley.shared.guns.api.GunChannels;
import com.grahambartley.shared.guns.control.Aims;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class ServerStances {

  private record ToOthers(ServerPlayerEntity player) implements ClipOutput {
    @Override
    public void start(final ClipPlay play) {
      PlayerClips.startForOthers(player, play);
    }

    @Override
    public void stop(final ClipChannel channel) {
      PlayerClips.stop(player, channel);
    }
  }

  private ServerStances() {}

  public static void follow(final ServerPlayerEntity player) {
    if (GunStances.isNew(player)) {
      clear(player);
    }
    GunStances.follow(player, Aims.raising(player), Aims.steadying(player), new ToOthers(player));
  }

  private static void clear(final ServerPlayerEntity player) {
    for (final Hand hand : Hand.values()) {
      PlayerClips.stop(player, GunChannels.pose(hand));
      PlayerClips.stop(player, GunChannels.move(hand));
      PlayerClips.stop(player, GunChannels.action(hand));
    }
  }
}
