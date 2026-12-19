package com.grahambartley.shared.gametest;

import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.util.Identifier;

final class JoinedPlayer {

  private final EmbeddedChannel channel;
  private final List<Identifier> channelsAtJoin;
  private final List<Runnable> beforeEachTick = new CopyOnWriteArrayList<>();
  private OptionalInt lastConfirmedTeleport = OptionalInt.empty();

  JoinedPlayer(EmbeddedChannel channel, List<Identifier> channelsAtJoin) {
    this.channel = channel;
    this.channelsAtJoin = List.copyOf(channelsAtJoin);
  }

  EmbeddedChannel channel() {
    return channel;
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
    beforeEachTick.forEach(Runnable::run);
  }

  boolean confirmsTeleport(int teleportId) {
    if (lastConfirmedTeleport.isPresent() && lastConfirmedTeleport.getAsInt() == teleportId) {
      return false;
    }
    lastConfirmedTeleport = OptionalInt.of(teleportId);
    return true;
  }
}
