package com.grahambartley.shared.animation;

import com.grahambartley.shared.animation.network.StartClipPayload;
import com.grahambartley.shared.animation.network.StopClipPayload;
import com.grahambartley.shared.animation.sync.ServerClips;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class AnimationMod implements ModInitializer {

  @Override
  public void onInitialize() {
    PayloadTypeRegistry.playS2C().register(StartClipPayload.ID, StartClipPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(StopClipPayload.ID, StopClipPayload.CODEC);
    EntityTrackingEvents.START_TRACKING.register(ServerClips::showTo);
    ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
        (player, from, to) -> ServerClips.showOwn(player));
    ServerPlayerEvents.AFTER_RESPAWN.register(
        (from, to, alive) -> {
          if (alive) {
            ServerClips.carry(from, to);
          }
        });
  }
}
