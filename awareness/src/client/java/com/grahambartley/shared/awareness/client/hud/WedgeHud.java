package com.grahambartley.shared.awareness.client.hud;

import com.grahambartley.shared.awareness.client.look.AwarenessColours;
import com.grahambartley.shared.awareness.client.look.Chevron;
import com.grahambartley.shared.awareness.client.look.Fade;
import com.grahambartley.shared.awareness.client.look.Triangle;
import com.grahambartley.shared.awareness.client.look.WedgeGeometry;
import com.grahambartley.shared.awareness.client.look.WedgeLook;
import com.grahambartley.shared.awareness.client.look.WedgeOrder;
import com.grahambartley.shared.awareness.client.look.WedgePixels;
import com.grahambartley.shared.awareness.client.track.TrackedWatcher;
import com.grahambartley.shared.awareness.level.AwarenessState;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector2f;

final class WedgeHud {

  private WedgeHud() {}

  static void draw(
      final DrawContext context,
      final Collection<TrackedWatcher> watchers,
      final Vec3d playerEyes,
      final float cameraYaw,
      final float now) {
    final List<TrackedWatcher> shown =
        WedgeOrder.shown(
            watchers.stream().filter(TrackedWatcher::placed).toList(),
            TrackedWatcher::value,
            TrackedWatcher::distance);
    final int centreX = context.getScaledWindowWidth() / 2;
    final int centreY = context.getScaledWindowHeight() / 2;
    for (final TrackedWatcher watcher : shown.reversed()) {
      final float yaw = WedgeGeometry.relativeYaw(watcher.yaw(now), cameraYaw);
      final float length = watcher.length(now);
      final float alpha =
          Fade.alpha(watcher.removedAt(), now)
              * (watcher.state() == AwarenessState.ALERTED
                  ? WedgeLook.flashAlpha(now - watcher.alertedAt())
                  : 1.0F);
      final Triangle wedge = WedgeGeometry.wedge(centreX, centreY, yaw, length);
      drawWedge(context, wedge, watcher.state(), alpha);
      final Chevron chevron = Chevron.of(watcher.eyes().y - playerEyes.y);
      if (chevron != Chevron.NONE) {
        final Vector2f at = WedgeGeometry.chevronCentre(centreX, centreY, yaw, length);
        drawChevron(context, chevron, at, alpha);
      }
    }
  }

  private static void drawWedge(
      final DrawContext context,
      final Triangle wedge,
      final AwarenessState state,
      final float alpha) {
    final Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
    final VertexConsumer buffer = context.getVertexConsumers().getBuffer(RenderLayer.getGui());
    final int fill =
        WedgeLook.argb(WedgeLook.fillColour(state), WedgeLook.fillAlpha(state) * alpha);
    final int outline = WedgeLook.argb(AwarenessColours.WHITE, alpha);
    for (final WedgePixels.Run run : WedgePixels.runs(wedge, WedgeLook.outlined(state))) {
      final int colour = run.cell() == WedgePixels.Cell.OUTLINE ? outline : fill;
      buffer.vertex(matrix, run.fromX(), run.y(), 0.0F).color(colour);
      buffer.vertex(matrix, run.fromX(), run.y() + 1, 0.0F).color(colour);
      buffer.vertex(matrix, run.toX(), run.y() + 1, 0.0F).color(colour);
      buffer.vertex(matrix, run.toX(), run.y(), 0.0F).color(colour);
    }
    context.draw();
  }

  private static void drawChevron(
      final DrawContext context, final Chevron chevron, final Vector2f at, final float alpha) {
    final Identifier sprite = chevron == Chevron.UP ? Sprites.CHEVRON_UP : Sprites.CHEVRON_DOWN;
    RenderSystem.enableBlend();
    context.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
    context.getMatrices().push();
    context.getMatrices().translate(Math.round(at.x), Math.round(at.y), 0.0F);
    context.drawGuiTexture(
        sprite,
        -Sprites.CHEVRON_WIDTH / 2,
        -(Sprites.CHEVRON_HEIGHT - 1) / 2,
        Sprites.CHEVRON_WIDTH,
        Sprites.CHEVRON_HEIGHT);
    context.getMatrices().pop();
    context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    RenderSystem.disableBlend();
  }
}
