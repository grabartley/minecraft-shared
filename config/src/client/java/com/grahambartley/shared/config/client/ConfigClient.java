package com.grahambartley.shared.config.client;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.client.command.ClientConfigCommands;
import com.grahambartley.shared.config.network.ConfigReplyPayload;
import com.grahambartley.shared.config.network.ConfigSyncPayload;
import com.grahambartley.shared.config.network.ConfigWire;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ConfigClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    ClientPlayNetworking.registerGlobalReceiver(
        ConfigSyncPayload.ID,
        (payload, context) ->
            ConfigWire.decode(payload.body())
                .ifPresentOrElse(
                    SyncedConfigs::accept,
                    () ->
                        Config.LOGGER.warn(
                            "Ignored world settings the server sent that do not decode")));
    ClientPlayNetworking.registerGlobalReceiver(
        ConfigReplyPayload.ID, (payload, context) -> PendingEdits.reply(payload));
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, client) -> {
          SyncedConfigs.clear();
          PendingEdits.clear();
        });
    ClientLifecycleEvents.CLIENT_STARTED.register(client -> ClientConfigs.loadAll());
    ClientCommandRegistrationCallback.EVENT.register(
        (dispatcher, registries) ->
            ConfigRegistry.specs()
                .forEach(spec -> ClientConfigCommands.register(dispatcher, spec)));
  }
}
