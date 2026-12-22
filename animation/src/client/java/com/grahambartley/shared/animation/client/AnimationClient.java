package com.grahambartley.shared.animation.client;

import com.grahambartley.shared.animation.client.clip.ClipReload;
import com.grahambartley.shared.animation.client.play.ClientPlays;
import com.grahambartley.shared.animation.client.play.PlayedBy;
import com.grahambartley.shared.animation.network.StartClipPayload;
import com.grahambartley.shared.animation.network.StopClipPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resource.ResourceType;

public final class AnimationClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    ClientPlayNetworking.registerGlobalReceiver(
        StartClipPayload.ID,
        (payload, context) ->
            ClientPlays.start(
                payload.entityId(), payload.play(), payload.elapsed(), PlayedBy.SERVER));
    ClientPlayNetworking.registerGlobalReceiver(
        StopClipPayload.ID,
        (payload, context) ->
            ClientPlays.stop(payload.entityId(), payload.channel(), PlayedBy.SERVER));
    ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
        .registerReloadListener(new ClipReload());
    ClientTickEvents.END_WORLD_TICK.register(world -> ClientPlays.tick());
    ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> ClientPlays.forget(entity));
  }
}
