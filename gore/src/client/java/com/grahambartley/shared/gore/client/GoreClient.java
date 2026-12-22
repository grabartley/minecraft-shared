package com.grahambartley.shared.gore.client;

import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.SplatterLook;
import com.grahambartley.shared.gore.client.blood.BloodFx;
import com.grahambartley.shared.gore.client.hud.GoreSignsHud;
import com.grahambartley.shared.gore.client.option.GoreLevelCommand;
import com.grahambartley.shared.gore.client.option.GoreLevelStore;
import com.grahambartley.shared.gore.client.particle.FlatDecalParticle;
import com.grahambartley.shared.gore.client.wound.HumanoidWoundFeature;
import com.grahambartley.shared.gore.client.wound.PlayerLimbFeature;
import com.grahambartley.shared.gore.client.wound.PlayerWoundFeature;
import com.grahambartley.shared.gore.client.wound.RigBodies;
import com.grahambartley.shared.gore.client.wound.SeveredPieces;
import com.grahambartley.shared.gore.client.wound.VanillaBody;
import com.grahambartley.shared.gore.client.wound.WoundLooks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;

public final class GoreClient implements ClientModInitializer {

  @Override
  @SuppressWarnings({"rawtypes", "unchecked"})
  public void onInitializeClient() {
    ClientLifecycleEvents.CLIENT_STARTED.register(
        client -> GoreLevelStore.load(FabricLoader.getInstance().getConfigDir()));
    ClientCommandRegistrationCallback.EVENT.register(
        (dispatcher, registries) -> GoreLevelCommand.register(dispatcher));
    FlatDecalParticle.register();
    BloodFx.register();
    RigBodies.register();
    SeveredPieces.register();
    GoreSignsHud.register();
    GoreClientEvents.LEVEL_CHANGED.register(
        (before, after) -> {
          if (SplatterLook.redrawNeeded(before, after)) {
            FlatDecalParticle.dropAll();
          }
          if (WoundLooks.ofPiece(after).isEmpty()) {
            SeveredPieces.dropPieces();
          }
        });
    LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
        (entityType, renderer, helper, context) -> {
          if (renderer instanceof PlayerEntityRenderer players) {
            helper.register(new PlayerWoundFeature(players));
            helper.register(new PlayerLimbFeature(players));
          } else {
            final LivingEntityRenderer living = renderer;
            VanillaBody.of(living.getModel())
                .ifPresent(body -> helper.register(new HumanoidWoundFeature(living, body)));
          }
        });
  }
}
