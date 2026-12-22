package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.fire.GunEntities;
import com.grahambartley.shared.guns.network.GunDataPayload;
import com.grahambartley.shared.guns.network.RecoilPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;

public final class GunsClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    InteractKey.register();
    EntityRendererRegistry.register(GunEntities.BULLET, FlyingItemEntityRenderer::new);
    ClientPlayNetworking.registerGlobalReceiver(
        GunDataPayload.ID, (payload, context) -> GunDefinitions.client(payload.data()));
    ClientPlayNetworking.registerGlobalReceiver(
        RecoilPayload.ID,
        (payload, context) -> ViewKick.kick(payload.degrees(), payload.settleTicks()));
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, client) -> {
          GunDefinitions.client(GunData.EMPTY);
          ViewKick.reset();
          ClientAim.reset();
          GunInput.reset();
        });
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> {
          ViewKick.tick(client.player);
          ReloadKey.tick();
          InteractKey.tick(client);
          GunInput.tick(client);
          ClientAim.tick(client);
        });
  }
}
