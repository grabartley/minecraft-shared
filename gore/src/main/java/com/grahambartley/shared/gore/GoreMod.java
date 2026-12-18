package com.grahambartley.shared.gore;

import com.grahambartley.shared.gore.bleed.GoreSounds;
import com.grahambartley.shared.gore.bleed.WoundSearing;
import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.command.GoreCommand;
import com.grahambartley.shared.gore.limb.HandLimits;
import com.grahambartley.shared.gore.limb.LimbCostData;
import com.grahambartley.shared.gore.migration.BodyAdoption;
import com.grahambartley.shared.gore.particle.GoreParticles;
import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import com.grahambartley.shared.gore.sever.BodyRuleData;
import com.grahambartley.shared.gore.sever.BodyZoneData;
import com.grahambartley.shared.gore.sever.Severing;
import com.grahambartley.shared.gore.spray.Sprays;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public final class GoreMod implements ModInitializer {

  @Override
  public void onInitialize() {
    Bodies.register();
    GoreSounds.register();
    GoreParticles.register();
    BodyZoneData.register();
    BodyRuleData.register();
    LimbCostData.register();
    Severing.register();
    Sprays.register();
    WoundSearing.register();
    HandLimits.register();
    ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> BodyAdoption.onLoad(entity));
    ServerPlayerEvents.COPY_FROM.register(
        (oldPlayer, newPlayer, alive) -> {
          if (!alive) {
            Bodies.keep(newPlayer, Bodies.state(oldPlayer).afterDeath());
          }
        });
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, registries, environment) -> GoreCommand.register(dispatcher));
    ServerLifecycleEvents.SERVER_STARTING.register(GoreSettingsStore::load);
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> GoreSettingsStore.reset());
  }
}
