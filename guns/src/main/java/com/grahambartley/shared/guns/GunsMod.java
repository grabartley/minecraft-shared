package com.grahambartley.shared.guns;

import com.grahambartley.shared.guns.api.GunsConfig;
import com.grahambartley.shared.guns.clip.ServerStances;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.control.ControlHints;
import com.grahambartley.shared.guns.control.GunGuards;
import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.control.Triggers;
import com.grahambartley.shared.guns.data.GunDataLoader;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.effect.GunLights;
import com.grahambartley.shared.guns.effect.HeldEffects;
import com.grahambartley.shared.guns.fire.Bursts;
import com.grahambartley.shared.guns.fire.GunBlocks;
import com.grahambartley.shared.guns.fire.GunEntities;
import com.grahambartley.shared.guns.fire.GunParticles;
import com.grahambartley.shared.guns.fire.Subduing;
import com.grahambartley.shared.guns.item.PressedClears;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.reload.Charging;
import com.grahambartley.shared.guns.reload.Cleaning;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.settings.GunSettingsCommand;
import com.grahambartley.shared.guns.settings.GunSettingsStore;
import com.grahambartley.shared.guns.state.GunComponents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.WorldSavePath;

public final class GunsMod implements ModInitializer {

  @Override
  public void onInitialize() {
    GunComponents.register();
    GunBlocks.register();
    GunEntities.register();
    GunParticles.register();
    GunNetworking.register();
    ControlHints.register();
    Subduing.register();
    UseItemCallback.EVENT.register(Charging::use);
    GunGuards.register();
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, registries, environment) -> GunSettingsCommand.register(dispatcher));
    GunsConfig.SPEC.register();
    ResourceManagerHelper.get(ResourceType.SERVER_DATA).registerReloadListener(new GunDataLoader());
    ServerLifecycleEvents.SERVER_STARTING.register(
        server -> GunSettingsStore.create(server.getSavePath(WorldSavePath.ROOT)));
    ServerLifecycleEvents.END_DATA_PACK_RELOAD.register(
        (server, resources, success) -> GunNetworking.syncAll(server));
    ServerLifecycleEvents.SERVER_STOPPING.register(server -> GunLights.clear());
    ServerLifecycleEvents.SERVER_STOPPED.register(
        server -> {
          GunDefinitions.overrides(GunOverrides.NONE);
          Bursts.clear();
        });
    ServerPlayConnectionEvents.JOIN.register(
        (handler, sender, server) -> GunNetworking.sync(handler.getPlayer()));
    ServerTickEvents.END_SERVER_TICK.register(
        server -> {
          server.getPlayerManager().getPlayerList().forEach(GunReadiness::watch);
          server.getPlayerManager().getPlayerList().forEach(ControlHints::tick);
          Bursts.tick();
          KeyedReloads.tick();
          PressedClears.tick();
          Aims.tick();
          Triggers.tick();
          server.getPlayerManager().getPlayerList().forEach(Cleaning::watch);
          server.getPlayerManager().getPlayerList().forEach(ServerStances::follow);
          server.getPlayerManager().getPlayerList().forEach(HeldEffects::tick);
          GunLights.settle();
        });
  }
}
