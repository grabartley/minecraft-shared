package com.grahambartley.shared.grapple.client;

import com.grahambartley.shared.grapple.client.rope.HeldViews;
import com.grahambartley.shared.grapple.client.rope.PullRopes;
import com.grahambartley.shared.grapple.network.PullEndedPayload;
import com.grahambartley.shared.grapple.network.PullStartedPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public final class GrappleClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    ClientPlayNetworking.registerGlobalReceiver(
        PullStartedPayload.ID, (payload, context) -> PullRopes.started(payload));
    ClientPlayNetworking.registerGlobalReceiver(
        PullEndedPayload.ID, (payload, context) -> PullRopes.ended(payload.playerId()));
    ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> PullRopes.clear());
    ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> PullRopes.ended(entity.getId()));
    WorldRenderEvents.AFTER_ENTITIES.register(PullRopes::draw);
    WorldRenderEvents.END.register(context -> HeldViews.clear());
  }
}
