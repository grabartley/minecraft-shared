package com.grahambartley.shared.awareness.client.hud;

import com.grahambartley.shared.awareness.Awareness;
import com.grahambartley.shared.awareness.client.option.AwarenessOptions;
import com.grahambartley.shared.awareness.client.track.ClientWatchers;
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
        || client.options.hudHidden
        || client.getDebugHud().shouldShowDebugHud()
        || !ProjectionCapture.captured()
        || watchers.all().isEmpty()) {
      return;
    }
    client.getProfiler().push(Awareness.MOD_ID);
    final float tickDelta = counter.getTickDelta(false);
    final float now = watchers.now() + tickDelta;
    if (AwarenessOptions.wedges()) {
      WedgeHud.draw(
          context,
          watchers.all(),
          client.player.getCameraPosVec(tickDelta),
          ProjectionCapture.cameraYaw(),
          now);
    }
    if (AwarenessOptions.markers()) {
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
