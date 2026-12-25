package com.grahambartley.shared.config;

import com.grahambartley.shared.config.command.ServerConfigCommands;
import com.grahambartley.shared.config.network.ConfigNetworking;
import com.grahambartley.shared.config.network.ConfigSync;
import com.grahambartley.shared.config.world.WorldConfigs;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;

public final class ConfigMod implements ModInitializer {

  private static final Identifier AFTER_MOD_COMMANDS = Config.id("after_mod_commands");

  @Override
  public void onInitialize() {
    ConfigNetworking.register();
    CommandRegistrationCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_MOD_COMMANDS);
    CommandRegistrationCallback.EVENT.register(
        AFTER_MOD_COMMANDS,
        (dispatcher, registries, environment) ->
            ConfigRegistry.specs()
                .forEach(spec -> ServerConfigCommands.register(dispatcher, spec)));
    ServerLifecycleEvents.SERVER_STARTING.register(
        server -> WorldConfigs.ensureOpen(server.getSavePath(WorldSavePath.ROOT)));
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> WorldConfigs.close());
    ServerPlayConnectionEvents.JOIN.register(
        (handler, sender, server) -> ConfigSync.sendAll(handler.getPlayer()));
  }
}
