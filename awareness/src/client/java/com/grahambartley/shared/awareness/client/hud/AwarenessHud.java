package com.grahambartley.shared.awareness.client.hud;

import com.grahambartley.shared.awareness.Awareness;
import com.grahambartley.shared.awareness.api.AwarenessConfig;
import com.grahambartley.shared.awareness.client.track.ClientWatchers;
import com.grahambartley.shared.config.client.api.ClientSettings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public final class AwarenessHud {

  private AwarenessHud() {}

  public static void render(
      final DrawContext context, final RenderTickCounter counter, final ClientWatchers watchers) {
    final MinecraftClient client = MinecraftClient.getInstance();
    if (client.player == null
        || client.world == null
        || !ProjectionCapture.captured()
        || watchers.all().isEmpty()) {
      return;
    }
    final HudParts parts =
        HudParts.of(
            client.options.hudHidden,
            client.getDebugHud().shouldShowDebugHud(),
            ClientSettings.value(AwarenessConfig.WEDGES),
            ClientSettings.value(AwarenessConfig.MARKERS));
    if (!parts.any()) {
      return;
    }
    client.getProfiler().push(Awareness.MOD_ID);
    final float tickDelta = counter.getTickDelta(false);
    final float now = watchers.now() + tickDelta;
    if (parts.wedges()) {
      WedgeHud.draw(
          context,
          watchers.all(),
          client.player.getCameraPosVec(tickDelta),
          ProjectionCapture.cameraYaw(),
          now);
    }
    if (parts.markers()) {
      MarkerHud.draw(
          context,
          client.world,
          watchers.all(),
          now,
          tickDelta,
          client.getWindow().getScaleFactor());
    }
    client.getProfiler().pop();
  }
}
