package com.grahambartley.shared.gore.client;

import com.grahambartley.shared.gore.client.blood.BloodFx;
import com.grahambartley.shared.gore.client.hud.GoreSignsHud;
import com.grahambartley.shared.gore.client.option.GoreLevelCommand;
import com.grahambartley.shared.gore.client.option.GoreOptions;
import com.grahambartley.shared.gore.client.particle.FlatDecalParticle;
import com.grahambartley.shared.gore.client.wound.PlayerLimbFeature;
import com.grahambartley.shared.gore.client.wound.PlayerWoundFeature;
import com.grahambartley.shared.gore.client.wound.RigBodies;
import com.grahambartley.shared.gore.client.wound.SeveredPieces;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.render.entity.PlayerEntityRenderer;

public final class GoreClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    ClientLifecycleEvents.CLIENT_STARTED.register(
        client -> GoreOptions.load(FabricLoader.getInstance().getConfigDir()));
    ClientCommandRegistrationCallback.EVENT.register(
        (dispatcher, registries) -> GoreLevelCommand.register(dispatcher));
    FlatDecalParticle.register();
    BloodFx.register();
    RigBodies.register();
    SeveredPieces.register();
    GoreSignsHud.register();
    LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
        (entityType, renderer, helper, context) -> {
          if (renderer instanceof PlayerEntityRenderer players) {
            helper.register(new PlayerWoundFeature(players));
            helper.register(new PlayerLimbFeature(players));
          }
        });
  }
}
