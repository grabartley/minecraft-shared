package com.grahambartley.shared.gametest;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public final class GametestModule implements ModInitializer {

  @Override
  public void onInitialize() {
    ServerPlayConnectionEvents.INIT.register(
        (handler, server) ->
            JoinedPlayers.find(handler.player.getUuid())
                .ifPresent(joined -> joined.declareChannelsAtJoin(handler)));
    ServerTickEvents.START_SERVER_TICK.register(JoinedPlayers::tick);
  }
}
