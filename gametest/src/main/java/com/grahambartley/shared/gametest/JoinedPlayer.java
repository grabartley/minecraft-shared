package com.grahambartley.shared.gametest;

import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.util.Identifier;

final class JoinedPlayer {

  private final EmbeddedChannel channel;
  private final List<Identifier> channelsAtJoin;
  private final boolean runsPlayerTick;
  private final List<Runnable> beforeEachTick = new ArrayList<>();
  private OptionalInt lastConfirmedTeleport = OptionalInt.empty();

  JoinedPlayer(EmbeddedChannel channel, List<Identifier> channelsAtJoin, boolean runsPlayerTick) {
    this.channel = channel;
    this.channelsAtJoin = List.copyOf(channelsAtJoin);
    this.runsPlayerTick = runsPlayerTick;
  }

  EmbeddedChannel channel() {
    return channel;
  }

  boolean runsPlayerTick() {
    return runsPlayerTick;
  }

  void declareChannelsAtJoin(ServerPlayNetworkHandler handler) {
    if (!channelsAtJoin.isEmpty()) {
      ClientActions.declareChannels(handler, channelsAtJoin);
    }
  }

  void beforeEachTick(Runnable action) {
    beforeEachTick.add(action);
  }

  void runBeforeTick() {
    List.copyOf(beforeEachTick).forEach(Runnable::run);
  }

  boolean confirmsTeleport(int teleportId) {
    if (lastConfirmedTeleport.isPresent() && lastConfirmedTeleport.getAsInt() == teleportId) {
      return false;
    }
    lastConfirmedTeleport = OptionalInt.of(teleportId);
    return true;
  }
}
