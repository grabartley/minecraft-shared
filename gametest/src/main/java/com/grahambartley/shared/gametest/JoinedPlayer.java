package com.grahambartley.shared.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.ClientConnection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

final class JoinedPlayer {

  private final GameProfile profile;
  private final MinecraftServer server;
  private final EmbeddedChannel channel;
  private final List<Identifier> channelsAtJoin;
  private final boolean runsPlayerTick;
  private final List<Runnable> beforeEachTick = new ArrayList<>();

  JoinedPlayer(
      GameProfile profile,
      MinecraftServer server,
      EmbeddedChannel channel,
      List<Identifier> channelsAtJoin,
      boolean runsPlayerTick) {
    this.profile = profile;
    this.server = server;
    this.channel = channel;
    this.channelsAtJoin = List.copyOf(channelsAtJoin);
    this.runsPlayerTick = runsPlayerTick;
  }

  GameProfile profile() {
    return profile;
  }

  MinecraftServer server() {
    return server;
  }

  EmbeddedChannel channel() {
    return channel;
  }

  ClientConnection connection() {
    return channel.pipeline().get(ClientConnection.class);
  }

  Optional<ServerPlayerEntity> current() {
    return Optional.ofNullable(server.getPlayerManager().getPlayer(profile.getId()));
  }

  void declareChannelsAtJoin(ServerPlayNetworkHandler handler) {
    if (!channelsAtJoin.isEmpty()) {
      ClientActions.declareChannels(handler, channelsAtJoin);
    }
  }

  void beforeEachTick(Runnable action) {
    beforeEachTick.add(action);
  }

  void tick(Runnable playerTick) {
    List.copyOf(beforeEachTick).forEach(Runnable::run);
    if (runsPlayerTick) {
      playerTick.run();
    }
  }
}
