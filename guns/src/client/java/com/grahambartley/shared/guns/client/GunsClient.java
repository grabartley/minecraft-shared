package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.fire.Blooms;
import com.grahambartley.shared.guns.fire.GunEntities;
import com.grahambartley.shared.guns.network.GunDataPayload;
import com.grahambartley.shared.guns.network.RecoilPayload;
import com.grahambartley.shared.guns.network.ReloadStepPayload;
import com.grahambartley.shared.guns.network.TracerPayload;
import com.grahambartley.shared.guns.reload.Cleaning;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;

public final class GunsClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    ReloadKey.register();
    InteractKey.register();
    GunActionKeys.register();
    AmmoCounter.register();
    CountedName.register();
    RefusalLine.register();
    GunLines.register();
    EntityRendererRegistry.register(GunEntities.BULLET, FlyingItemEntityRenderer::new);
    ClientPlayNetworking.registerGlobalReceiver(
        GunDataPayload.ID,
        (payload, context) -> {
          GunDefinitions.client(payload.data());
          GunClipPlayer.check(payload.data());
        });
    ClientPlayNetworking.registerGlobalReceiver(
        RecoilPayload.ID,
        (payload, context) -> {
          ViewKick.kick(payload.kick(), payload.settleTicks());
          if (context.player() != null) {
            Blooms.set(context.player(), payload.bloom());
          }
        });
    ClientPlayNetworking.registerGlobalReceiver(
        ReloadStepPayload.ID, (payload, context) -> AmmoCounter.reload(context.player(), payload));
    ClientPlayNetworking.registerGlobalReceiver(
        TracerPayload.ID, (payload, context) -> TracerLines.add(payload));
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, client) -> {
          GunDefinitions.client(GunData.EMPTY);
          ViewKick.reset();
          ClientAim.reset();
          GunInput.reset();
          ScopeSway.reset();
          LoweredGun.reset();
          AmmoCounter.reset();
        });
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> {
          if (client.player != null) {
            GunReadiness.watch(client.player);
            Cleaning.watch(client.player);
          }
          ViewKick.tick(client.player);
          ReloadKey.tick();
          InteractKey.tick(client);
          GunActionKeys.tick(client);
          GunInput.tick(client);
          ClientAim.tick(client);
          ScopeSway.tick(client);
          GunClipPlayer.tick(client);
          LoweredGun.tick(client);
          AmmoCounter.tick(client);
          RefusalLine.tick(client);
          TracerLines.tick(client);
          OutlineOptic.tick(client);
        });
  }
}
