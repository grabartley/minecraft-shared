package com.grahambartley.shared.animation.client;

import com.grahambartley.shared.animation.client.clip.ExpectedClips;
import com.grahambartley.shared.animation.client.play.ClientPlays;
import com.grahambartley.shared.animation.network.StartClipPayload;
import com.grahambartley.shared.animation.network.StopClipPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class AnimationClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    ClientPlayNetworking.registerGlobalReceiver(
        StartClipPayload.ID,
        (payload, context) ->
            ClientPlays.start(payload.entityId(), payload.play(), payload.elapsed()));
    ClientPlayNetworking.registerGlobalReceiver(
        StopClipPayload.ID,
        (payload, context) -> ClientPlays.stop(payload.entityId(), payload.channel()));
    ClientTickEvents.END_WORLD_TICK.register(world -> ClientPlays.tick());
    ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> ClientPlays.forget(entity));
    ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ExpectedClips.check());
  }
}
