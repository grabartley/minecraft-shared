package com.grahambartley.shared.awareness.client.hud;

import com.grahambartley.shared.awareness.client.look.AwarenessColours;
import com.grahambartley.shared.awareness.client.look.Fade;
import com.grahambartley.shared.awareness.client.look.MarkerLook;
import com.grahambartley.shared.awareness.client.look.MarkerShape;
import com.grahambartley.shared.awareness.client.track.TrackedWatcher;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Collection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector2f;
import org.joml.Vector3f;

final class MarkerHud {

  private MarkerHud() {}

  static void draw(
      final DrawContext context,
      final ClientWorld world,
      final Collection<TrackedWatcher> watchers,
      final float now,
      final float tickDelta,
      final double guiScale) {
    final Vec3d camera = ProjectionCapture.camera();
    final float size = MarkerLook.drawScale(guiScale);
    for (final TrackedWatcher watcher : watchers) {
      final MarkerShape shape = MarkerShape.of(watcher.state());
      if (!watcher.placed() || !watcher.markerClear() || shape == MarkerShape.NONE) {
        continue;
      }
      final Vec3d marker =
          WatcherPlaces.markerAt(world, watcher.ref(), tickDelta).orElse(watcher.marker());
      ScreenProjection.project(
              ProjectionCapture.projection(),
              ProjectionCapture.view(),
              new Vector3f(
                  (float) (marker.x - camera.x),
                  (float) (marker.y - camera.y),
                  (float) (marker.z - camera.z)),
              context.getScaledWindowWidth(),
              context.getScaledWindowHeight())
          .ifPresent(
              at ->
                  drawOne(
                      context,
                      watcher,
                      shape,
                      snap(at, guiScale),
                      Fade.alpha(watcher.removedAt(), now),
                      now,
                      size));
    }
    context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    RenderSystem.disableBlend();
  }

  private static void drawOne(
      final DrawContext context,
      final TrackedWatcher watcher,
      final MarkerShape shape,
      final Vector2f at,
      final float alpha,
      final float now,
      final float size) {
    RenderSystem.enableBlend();
    final MatrixStack matrices = context.getMatrices();
    matrices.push();
    matrices.translate(at.x, at.y, 0.0F);
    matrices.scale(size, size, 1.0F);
    final int left = -MarkerLook.WIDTH / 2;
    final int top = -MarkerLook.HEIGHT;
    if (shape == MarkerShape.EXCLAMATION) {
      final float pop = MarkerLook.popScale(now - watcher.alertedAt());
      final int half = MarkerLook.HEIGHT / 2;
      matrices.translate(0.0F, -half, 0.0F);
      matrices.scale(pop, pop, 1.0F);
      context.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
      context.drawGuiTexture(Sprites.EXCLAMATION, left, -half, MarkerLook.WIDTH, MarkerLook.HEIGHT);
    } else {
      final int colour = AwarenessColours.of(watcher.state());
      context.setShaderColor(
          AwarenessColours.red(colour),
          AwarenessColours.green(colour),
          AwarenessColours.blue(colour),
          alpha);
      final int rows = MarkerLook.fillRows(watcher.removed() ? 0 : watcher.value());
      if (rows > 0) {
        final int fromRow = MarkerLook.FILL_TOP + MarkerLook.FILL_ROWS - rows;
        context.drawGuiTexture(
            Sprites.FILL,
            MarkerLook.WIDTH,
            MarkerLook.HEIGHT,
            0,
            fromRow,
            left,
            top + fromRow,
            MarkerLook.WIDTH,
            rows);
      }
      context.drawGuiTexture(Sprites.DIAMOND, left, top, MarkerLook.WIDTH, MarkerLook.HEIGHT);
      if (shape == MarkerShape.QUESTION) {
        context.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        context.drawGuiTexture(Sprites.QUESTION, left, top, MarkerLook.WIDTH, MarkerLook.HEIGHT);
      }
    }
    matrices.pop();
  }

  private static Vector2f snap(final Vector2f at, final double guiScale) {
    return new Vector2f(
        (float) (Math.round(at.x * guiScale) / guiScale),
        (float) (Math.round(at.y * guiScale) / guiScale));
  }
}
