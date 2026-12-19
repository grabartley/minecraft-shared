package com.grahambartley.shared.awareness.client.hud;

import com.grahambartley.shared.awareness.client.look.Chevron;
import com.grahambartley.shared.awareness.client.look.Fade;
import com.grahambartley.shared.awareness.client.look.Triangle;
import com.grahambartley.shared.awareness.client.look.WedgeGeometry;
import com.grahambartley.shared.awareness.client.look.WedgeLook;
import com.grahambartley.shared.awareness.client.look.WedgeOrder;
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

final class WedgeHud {

  private static final float OUTLINE = 1.0F;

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
    final float centreX = context.getScaledWindowWidth() / 2.0F;
    final float centreY = context.getScaledWindowHeight() / 2.0F;
    for (final TrackedWatcher watcher : shown) {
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
        final float[] at = WedgeGeometry.chevronCentre(centreX, centreY, yaw, length);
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
    if (!WedgeLook.outlined(state)) {
      triangle(buffer, matrix, wedge, fill);
      context.draw();
      return;
    }
    final Triangle inner = wedge.inset(OUTLINE);
    triangle(buffer, matrix, inner, fill);
    final int outline = WedgeLook.argb(WedgeLook.WHITE, alpha);
    band(
        buffer,
        matrix,
        wedge.tipX(),
        wedge.tipY(),
        wedge.leftX(),
        wedge.leftY(),
        inner.leftX(),
        inner.leftY(),
        inner.tipX(),
        inner.tipY(),
        outline);
    band(
        buffer,
        matrix,
        wedge.leftX(),
        wedge.leftY(),
        wedge.rightX(),
        wedge.rightY(),
        inner.rightX(),
        inner.rightY(),
        inner.leftX(),
        inner.leftY(),
        outline);
    band(
        buffer,
        matrix,
        wedge.rightX(),
        wedge.rightY(),
        wedge.tipX(),
        wedge.tipY(),
        inner.tipX(),
        inner.tipY(),
        inner.rightX(),
        inner.rightY(),
        outline);
    context.draw();
  }

  private static void triangle(
      final VertexConsumer buffer, final Matrix4f matrix, final Triangle t, final int colour) {
    buffer.vertex(matrix, t.tipX(), t.tipY(), 0.0F).color(colour);
    buffer.vertex(matrix, t.leftX(), t.leftY(), 0.0F).color(colour);
    buffer.vertex(matrix, t.rightX(), t.rightY(), 0.0F).color(colour);
    buffer.vertex(matrix, t.rightX(), t.rightY(), 0.0F).color(colour);
  }

  private static void band(
      final VertexConsumer buffer,
      final Matrix4f matrix,
      final float ax,
      final float ay,
      final float bx,
      final float by,
      final float cx,
      final float cy,
      final float dx,
      final float dy,
      final int colour) {
    buffer.vertex(matrix, ax, ay, 0.0F).color(colour);
    buffer.vertex(matrix, bx, by, 0.0F).color(colour);
    buffer.vertex(matrix, cx, cy, 0.0F).color(colour);
    buffer.vertex(matrix, dx, dy, 0.0F).color(colour);
  }

  private static void drawChevron(
      final DrawContext context, final Chevron chevron, final float[] at, final float alpha) {
    final Identifier sprite = chevron == Chevron.UP ? Sprites.CHEVRON_UP : Sprites.CHEVRON_DOWN;
    RenderSystem.enableBlend();
    context.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
    context.getMatrices().push();
    context.getMatrices().translate(Math.round(at[0]), Math.round(at[1]), 0.0F);
    context.drawGuiTexture(
        sprite,
        -Sprites.CHEVRON_WIDTH / 2,
        -(Sprites.CHEVRON_HEIGHT - 1) / 2,
        Sprites.CHEVRON_WIDTH,
        Sprites.CHEVRON_HEIGHT);
    context.getMatrices().pop();
    context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
  }
}
