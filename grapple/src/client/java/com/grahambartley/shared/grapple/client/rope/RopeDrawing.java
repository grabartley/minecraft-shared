package com.grahambartley.shared.grapple.client.rope;

import com.grahambartley.shared.grapple.client.api.GrappleRope;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class RopeDrawing {

  private static final double HALF_WIDTH = 0.05;
  private static final int WHITE = 0xFFFFFFFF;

  private RopeDrawing() {}

  public static void draw(
      final WorldRenderContext context,
      final PlayerEntity player,
      final Vec3d target,
      final GrappleRope rope) {
    if (context.consumers() == null || context.matrixStack() == null) {
      return;
    }
    final Strip strip = new Strip(RopeStart.of(context, player, rope), target);
    final VertexConsumer buffer =
        context.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(rope.texture()));
    final int[] light = new int[strip.segments() + 1];
    for (int point = 0; point < light.length; point++) {
      light[point] =
          WorldRenderer.getLightmapCoordinates(
              context.world(), BlockPos.ofFloored(strip.point(point)));
    }
    final Vec3d eye = context.camera().getPos();
    ribbon(context.matrixStack().peek(), buffer, strip, strip.across(), eye, light);
    ribbon(context.matrixStack().peek(), buffer, strip, strip.upright(), eye, light);
  }

  private static void ribbon(
      final MatrixStack.Entry entry,
      final VertexConsumer buffer,
      final Strip strip,
      final Vec3d sideways,
      final Vec3d eye,
      final int[] light) {
    final Vec3d side = sideways.multiply(HALF_WIDTH);
    for (int near = 0; near < strip.segments(); near++) {
      final int far = near + 1;
      final Vec3d start = strip.point(near).subtract(eye);
      final Vec3d end = strip.point(far).subtract(eye);
      final float startV = strip.alongTexture(near);
      final float endV = strip.alongTexture(far);
      vertex(entry, buffer, start.add(side), 0.0F, startV, light[near]);
      vertex(entry, buffer, start.subtract(side), 1.0F, startV, light[near]);
      vertex(entry, buffer, end.subtract(side), 1.0F, endV, light[far]);
      vertex(entry, buffer, end.add(side), 0.0F, endV, light[far]);
    }
  }

  private static void vertex(
      final MatrixStack.Entry entry,
      final VertexConsumer buffer,
      final Vec3d at,
      final float u,
      final float v,
      final int light) {
    buffer
        .vertex(entry, (float) at.x, (float) at.y, (float) at.z)
        .color(WHITE)
        .texture(u, v)
        .overlay(OverlayTexture.DEFAULT_UV)
        .light(light)
        .normal(entry, 0.0F, 1.0F, 0.0F);
  }

  record Strip(Vec3d from, Vec3d to) {

    private static final double NEARLY_VERTICAL = 0.99;

    double length() {
      return from.distanceTo(to);
    }

    int segments() {
      return Math.max(1, MathHelper.ceil(length()));
    }

    Vec3d point(final int segment) {
      return from.lerp(to, share(segment));
    }

    float alongTexture(final int segment) {
      return (float) (length() * share(segment));
    }

    Vec3d across() {
      final Vec3d along = to.subtract(from).normalize();
      final Vec3d reference =
          Math.abs(along.y) > NEARLY_VERTICAL ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
      return along.crossProduct(reference).normalize();
    }

    Vec3d upright() {
      return across().crossProduct(to.subtract(from).normalize());
    }

    private double share(final int segment) {
      return (double) segment / segments();
    }
  }
}
