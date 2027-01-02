package com.grahambartley.shared.config.client;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.client.command.ClientConfigCommands;
import com.grahambartley.shared.config.network.ConfigReplyPayload;
import com.grahambartley.shared.config.network.ConfigSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ConfigClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    ClientPlayNetworking.registerGlobalReceiver(
        ConfigSyncPayload.ID,
        (payload, context) -> payload.batch().ifPresent(SyncedConfigs::accept));
    ClientPlayNetworking.registerGlobalReceiver(
        ConfigReplyPayload.ID, (payload, context) -> PendingEdits.reply(payload));
    ClientPlayConnectionEvents.INIT.register((handler, client) -> forgetServer());
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> {
          if (client.world == null) {
            forgetServer();
          }
        });
    ClientLifecycleEvents.CLIENT_STARTED.register(client -> ClientConfigs.loadAll());
    ClientCommandRegistrationCallback.EVENT.register(
        (dispatcher, registries) ->
            ConfigRegistry.specs()
                .forEach(spec -> ClientConfigCommands.register(dispatcher, spec)));
  }

  private static void forgetServer() {
    SyncedConfigs.clear();
    PendingEdits.clear();
  }
}
