package com.grahambartley.shared.awareness.client;

import com.grahambartley.shared.awareness.Awareness;
import com.grahambartley.shared.awareness.client.hud.AwarenessHud;
import com.grahambartley.shared.awareness.client.hud.ProjectionCapture;
import com.grahambartley.shared.awareness.client.hud.WatcherPlaces;
import com.grahambartley.shared.awareness.client.sound.AwarenessSoundPlayer;
import com.grahambartley.shared.awareness.client.track.ClientWatchers;
import com.grahambartley.shared.awareness.network.AwarenessPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

public final class AwarenessClient implements ClientModInitializer {

  private static final ClientWatchers WATCHERS = new ClientWatchers();
  private static final AwarenessSoundPlayer SOUNDS = new AwarenessSoundPlayer();
  private static ClientWorld lastWorld;

  public static ClientWatchers watchers() {
    return WATCHERS;
  }

  @Override
  public void onInitializeClient() {
    ClientPlayNetworking.registerGlobalReceiver(
        AwarenessPayload.ID,
        (payload, context) -> {
          followWorld(context.client());
          SOUNDS.play(WATCHERS.accept(payload));
        });
    ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
    ClientTickEvents.END_CLIENT_TICK.register(AwarenessClient::tick);
    WorldRenderEvents.END.register(ProjectionCapture::capture);
    HudRenderCallback.EVENT.register(
        (context, counter) -> AwarenessHud.render(context, counter, WATCHERS));
  }

  private static void tick(final MinecraftClient client) {
    followWorld(client);
    if (client.world == null || client.player == null) {
      return;
    }
    client.getProfiler().push(Awareness.MOD_ID);
    WATCHERS.tick();
    WatcherPlaces.update(
        client.world,
        client.player,
        client.gameRenderer.getCamera().getPos(),
        WATCHERS.all(),
        WATCHERS.now());
    SOUNDS.tone(WATCHERS.toneOn(), WATCHERS.now());
    client.getProfiler().pop();
  }

  private static void followWorld(final MinecraftClient client) {
    if (client.world != lastWorld) {
      lastWorld = client.world;
      reset();
    }
  }

  private static void reset() {
    WATCHERS.clear();
    SOUNDS.stopTone();
  }
}
