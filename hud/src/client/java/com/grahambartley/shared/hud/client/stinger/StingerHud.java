package com.grahambartley.shared.hud.client.stinger;

import com.grahambartley.shared.hud.client.api.Stinger;
import com.grahambartley.shared.hud.client.mixin.BossBarHudAccessor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Util;

public final class StingerHud {

  private static final StingerPlayback PLAYBACK = new StingerPlayback(Util::getMeasuringTimeMs);

  private StingerHud() {}

  public static void register() {
    HudRenderCallback.EVENT.register(StingerHud::render);
    ClientPlayConnectionEvents.INIT.register((handler, client) -> PLAYBACK.clear());
    ClientTickEvents.END_CLIENT_TICK.register(StingerHud::tick);
  }

  public static void play(final Stinger stinger) {
    PLAYBACK.start(stinger, MinecraftClient.getInstance().getSoundManager());
  }

  public static boolean isPlaying() {
    return PLAYBACK.isPlaying();
  }

  private static void tick(final MinecraftClient client) {
    if (client.world == null) {
      PLAYBACK.clear();
    }
    PLAYBACK.advance(client.isPaused());
  }

  private static void render(final DrawContext context, final RenderTickCounter counter) {
    final MinecraftClient client = MinecraftClient.getInstance();
    PLAYBACK.advance(client.isPaused());
    if (!client.options.hudHidden) {
      PLAYBACK
          .motion()
          .ifPresent(
              motion ->
                  new StingerDrawing(context, client.textRenderer, motion)
                      .draw(PLAYBACK.keepBelow(bossBars(client))));
    }
  }

  private static int bossBars(final MinecraftClient client) {
    return ((BossBarHudAccessor) client.inGameHud.getBossBarHud()).gbHud$bossBars().size();
  }
}
